const crypto = require('crypto');
const jwt = require('jsonwebtoken');
const { db, SECRET } = require('../config/databases');

const STAFF = ['admin', 'security_agent'];

// Jeton révoqué en mémoire lors de la déconnexion (jti -> expMs)
const revokedTokens = new Map();

function pruneRevokedTokens() {
  const now = Date.now();
  for (const [jti, expMs] of revokedTokens.entries()) {
    if (expMs <= now) revokedTokens.delete(jti);
  }
}

function revokeToken(jti, expSeconds) {
  if (!jti) return;
  pruneRevokedTokens();
  const expMs = expSeconds ? expSeconds * 1000 : Date.now() + 8 * 3600 * 1000;
  revokedTokens.set(jti, expMs);
}

function getClientIp(req) {
  const forwarded = req.headers['x-forwarded-for'];
  if (typeof forwarded === 'string' && forwarded.trim()) {
    return forwarded.split(',')[0].trim();
  }
  return req.ip || (req.socket && req.socket.remoteAddress) || '';
}

async function audit(user_id, action, collection_cible, cible_id, adresse_ip = null) {
  const id = `AUD-${Date.now()}-${crypto.randomBytes(2).toString('hex')}`;
  await db.collection('audit_logs').insertOne({
    _id: id,
    user_id,
    action,
    collection_cible,
    cible_id,
    timestamp: new Date(),
    adresse_ip,
  });
}

function auth(req, res, next) {
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7).trim() : header.replace('Bearer ', '').trim();
  if (!token) {
    return res.status(401).json({ erreur: 'Jeton absent ou expiré' });
  }
  try {
    const payload = jwt.verify(token, SECRET);
    if (payload.jti && revokedTokens.has(payload.jti)) {
      return res.status(401).json({ erreur: 'Session expirée, veuillez vous reconnecter' });
    }
    req.user = payload;
    req.token = token;
    next();
  } catch {
    res.status(401).json({ erreur: 'Jeton absent ou expiré' });
  }
}

const role = (...roles) => (req, res, next) =>
  req.user && roles.includes(req.user.role)
    ? next()
    : res.status(403).json({ erreur: 'Accès interdit' });

module.exports = {
  STAFF,
  auth,
  role,
  audit,
  getClientIp,
  revokeToken,
};
