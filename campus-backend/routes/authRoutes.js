const crypto = require('crypto');
const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { db, SECRET } = require('../config/databases');
const { auth, audit, getClientIp, revokeToken } = require('../middleware/auth');

const router = express.Router();

const MAX_FAILED_ATTEMPTS = 5;
const LOCK_DURATION_MS = 5 * 60 * 1000;
// Suivi des échecs de connexion par adresse e-mail normalisée
const failedLogins = new Map();

function getLockState(email) {
  const entry = failedLogins.get(email);
  if (!entry) return null;
  if (entry.lockedUntil && entry.lockedUntil <= Date.now()) {
    failedLogins.delete(email);
    return null;
  }
  return entry;
}

function recordFailure(email) {
  const current = getLockState(email) || { count: 0, lockedUntil: null };
  current.count += 1;
  if (current.count >= MAX_FAILED_ATTEMPTS) {
    current.lockedUntil = Date.now() + LOCK_DURATION_MS;
  }
  failedLogins.set(email, current);
  return current;
}

router.post('/login', async (req, res, next) => {
  try {
    const { email, mot_de_passe } = req.body || {};
    if (typeof email !== 'string' || typeof mot_de_passe !== 'string' || !email.trim() || !mot_de_passe) {
      return res.status(400).json({ erreur: 'email et mot_de_passe obligatoires' });
    }

    const normalizedEmail = email.trim().toLowerCase();
    const ip = getClientIp(req);

    const lockState = getLockState(normalizedEmail);
    if (lockState && lockState.lockedUntil) {
      const remainingMinutes = Math.max(1, Math.ceil((lockState.lockedUntil - Date.now()) / 60000));
      await audit('anonymous', 'LOGIN_BLOCKED', 'users', normalizedEmail, ip);
      return res.status(429).json({
        erreur: `Trop de tentatives échouées. Compte bloqué temporairement (${remainingMinutes} min).`,
      });
    }

    const user = await db.collection('users').findOne({ email: normalizedEmail });
    const passwordOk = user ? await bcrypt.compare(mot_de_passe, user.mot_de_passe) : false;

    if (!user || !passwordOk) {
      const updated = recordFailure(normalizedEmail);
      await audit(user ? user._id : 'anonymous', 'LOGIN_FAILED', 'users', normalizedEmail, ip);
      if (updated.lockedUntil) {
        return res.status(429).json({
          erreur: 'Trop de tentatives échouées. Compte bloqué temporairement (5 min).',
        });
      }
      return res.status(401).json({ erreur: 'Identifiants incorrects' });
    }

    if (!user.actif) {
      await audit(user._id, 'LOGIN_DISABLED_ACCOUNT', 'users', user._id, ip);
      return res.status(403).json({ erreur: 'Compte désactivé. Contactez un administrateur.' });
    }

    failedLogins.delete(normalizedEmail);
    const jti = crypto.randomUUID();
    const token = jwt.sign({ id: user._id, role: user.role, jti }, SECRET, { expiresIn: '8h' });

    await audit(user._id, 'LOGIN_SUCCESS', 'users', user._id, ip);

    res.json({
      token,
      id: user._id,
      nom: `${user.prenom} ${user.nom}`,
      role: user.role,
      email: user.email,
      departement: user.departement || '',
    });
  } catch (err) {
    next(err);
  }
});

router.post('/logout', auth, async (req, res, next) => {
  try {
    revokeToken(req.user.jti, req.user.exp);
    await audit(req.user.id, 'LOGOUT', 'users', req.user.id, getClientIp(req));
    res.json({ ok: true });
  } catch (err) {
    next(err);
  }
});

module.exports = router;
