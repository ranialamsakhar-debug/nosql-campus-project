const crypto = require('crypto');
const express = require('express');
const bcrypt = require('bcryptjs');
const { db } = require('../config/databases');
const { auth, role, audit, getClientIp } = require('../middleware/auth');
const {
  syncUserToNeo4j,
  syncBadgeToNeo4j,
  syncRuleToNeo4j,
  syncBuildingToNeo4j,
} = require('../services/neo4jSyncService');

const router = express.Router();

const VALID_ROLES = [
  'etudiant',
  'enseignant',
  'personnel',
  'admin',
  'security_agent',
  'visiteur',
  'responsable_departement',
  'auditeur',
];
const VALID_BADGE_TYPES = ['principal', 'secours', 'temporaire'];
const VALID_BADGE_STATUSES = ['actif', 'perdu', 'revoque'];
const VALID_SECURITY_LEVELS = ['public', 'restreint', 'critique'];

// ---------- UTILISATEURS ----------
router.get('/admin/users', auth, role('admin'), async (req, res, next) => {
  try {
    const users = await db.collection('users')
      .find({}, { projection: { mot_de_passe: 0 } })
      .sort({ _id: 1 })
      .toArray();
    res.json(users);
  } catch (err) {
    next(err);
  }
});

router.post('/admin/users', auth, role('admin'), async (req, res, next) => {
  try {
    const { prenom, nom, email, mot_de_passe, user_role, role: bodyRole, departement, ville, identifiant } = req.body || {};
    const targetRole = bodyRole || user_role;
    if (!prenom || !nom || !email || !mot_de_passe || !VALID_ROLES.includes(targetRole)) {
      return res.status(400).json({ erreur: 'prenom, nom, email, mot_de_passe et role valide sont obligatoires' });
    }

    const normalizedEmail = String(email).trim().toLowerCase();
    const existing = await db.collection('users').findOne({ email: normalizedEmail });
    if (existing) {
      return res.status(409).json({ erreur: 'Un utilisateur avec cet e-mail existe déjà' });
    }

    const userId = `u-${Date.now().toString().slice(-6)}-${crypto.randomBytes(1).toString('hex')}`;
    const hash = await bcrypt.hash(String(mot_de_passe), 10);
    const doc = {
      _id: userId,
      identifiant: identifiant ? String(identifiant).trim() : `USR-${Date.now().toString().slice(-5)}`,
      prenom: String(prenom).trim(),
      nom: String(nom).trim(),
      email: normalizedEmail,
      mot_de_passe: hash,
      role: targetRole,
      departement: departement ? String(departement).trim() : '',
      ville: ville ? String(ville).trim() : 'Casablanca',
      actif: true,
      date_creation: new Date(),
    };

    await db.collection('users').insertOne(doc);
    await syncUserToNeo4j(doc);
    await audit(req.user.id, 'CREATE_USER', 'users', doc._id, getClientIp(req));

    const { mot_de_passe: _, ...safeUser } = doc;
    res.status(201).json(safeUser);
  } catch (err) {
    next(err);
  }
});

router.patch('/admin/users/:id', auth, role('admin'), async (req, res, next) => {
  try {
    const existing = await db.collection('users').findOne({ _id: req.params.id });
    if (!existing) {
      return res.status(404).json({ erreur: 'Utilisateur introuvable' });
    }

    const updates = {};
    const { prenom, nom, email, role: newRole, departement, ville, actif, mot_de_passe } = req.body || {};
    if (typeof prenom === 'string' && prenom.trim()) updates.prenom = prenom.trim();
    if (typeof nom === 'string' && nom.trim()) updates.nom = nom.trim();
    if (typeof email === 'string' && email.trim()) updates.email = email.trim().toLowerCase();
    if (typeof newRole === 'string' && VALID_ROLES.includes(newRole)) updates.role = newRole;
    if (typeof departement === 'string') updates.departement = departement.trim();
    if (typeof ville === 'string') updates.ville = ville.trim();
    if (typeof actif === 'boolean') updates.actif = actif;
    if (typeof mot_de_passe === 'string' && mot_de_passe.length >= 6) {
      updates.mot_de_passe = await bcrypt.hash(mot_de_passe, 10);
    }

    if (Object.keys(updates).length === 0) {
      return res.status(400).json({ erreur: 'Aucune modification valide fournie' });
    }

    await db.collection('users').updateOne({ _id: existing._id }, { $set: updates });
    const updated = await db.collection('users').findOne({ _id: existing._id }, { projection: { mot_de_passe: 0 } });
    await syncUserToNeo4j(updated);
    await audit(req.user.id, 'UPDATE_USER', 'users', existing._id, getClientIp(req));

    res.json(updated);
  } catch (err) {
    next(err);
  }
});

// ---------- BADGES ----------
router.get('/admin/badges', auth, role('admin'), async (req, res, next) => {
  try {
    const [badges, users] = await Promise.all([
      db.collection('badges').find({}).sort({ _id: 1 }).toArray(),
      db.collection('users').find({}, { projection: { prenom: 1, nom: 1, role: 1 } }).toArray(),
    ]);
    const userMap = new Map(users.map(u => [u._id, u]));
    res.json(badges.map(b => {
      const u = userMap.get(b.user_id);
      return {
        ...b,
        user_nom: u ? `${u.prenom} ${u.nom}` : b.user_id,
        user_role: u ? u.role : '',
      };
    }));
  } catch (err) {
    next(err);
  }
});

router.post('/admin/badges', auth, role('admin'), async (req, res, next) => {
  try {
    const { user_id, type, jours_validite } = req.body || {};
    if (!user_id || !VALID_BADGE_TYPES.includes(type)) {
      return res.status(400).json({ erreur: 'user_id et type (principal|secours|temporaire) obligatoires' });
    }
    const user = await db.collection('users').findOne({ _id: String(user_id).trim() });
    if (!user) {
      return res.status(404).json({ erreur: 'Utilisateur introuvable' });
    }

    const now = new Date();
    const days = Number(jours_validite) > 0 ? Number(jours_validite) : (type === 'temporaire' ? 7 : 365);
    const exp = new Date(now.getTime() + days * 86400 * 1000);
    const badgeId = `BDG-${Date.now().toString().slice(-5)}-${crypto.randomBytes(1).toString('hex').toUpperCase()}`;

    const doc = {
      _id: badgeId,
      user_id: user._id,
      type,
      statut: 'actif',
      date_emission: now,
      date_expiration: exp,
    };

    await db.collection('badges').insertOne(doc);
    await syncBadgeToNeo4j(doc);
    await audit(req.user.id, 'CREATE_BADGE', 'badges', doc._id, getClientIp(req));

    res.status(201).json({ ...doc, user_nom: `${user.prenom} ${user.nom}`, user_role: user.role });
  } catch (err) {
    next(err);
  }
});

router.patch('/admin/badges/:id', auth, role('admin'), async (req, res, next) => {
  try {
    const badge = await db.collection('badges').findOne({ _id: req.params.id });
    if (!badge) {
      return res.status(404).json({ erreur: 'Badge introuvable' });
    }
    const { statut, date_expiration } = req.body || {};
    const updates = {};
    if (typeof statut === 'string' && VALID_BADGE_STATUSES.includes(statut)) {
      updates.statut = statut;
    }
    if (typeof date_expiration === 'string' && !Number.isNaN(new Date(date_expiration).getTime())) {
      updates.date_expiration = new Date(date_expiration);
    }
    if (!Object.keys(updates).length) {
      return res.status(400).json({ erreur: 'statut (actif|perdu|revoque) ou date_expiration attendu' });
    }

    await db.collection('badges').updateOne({ _id: badge._id }, { $set: updates });
    const updated = await db.collection('badges').findOne({ _id: badge._id });
    await syncBadgeToNeo4j(updated);
    await audit(req.user.id, 'UPDATE_BADGE', 'badges', badge._id, getClientIp(req));

    res.json(updated);
  } catch (err) {
    next(err);
  }
});

router.post('/admin/badges/:id/replace', auth, role('admin'), async (req, res, next) => {
  try {
    const oldBadge = await db.collection('badges').findOne({ _id: req.params.id });
    if (!oldBadge) {
      return res.status(404).json({ erreur: 'Badge introuvable' });
    }

    await db.collection('badges').updateOne({ _id: oldBadge._id }, { $set: { statut: 'revoque' } });
    await syncBadgeToNeo4j({ ...oldBadge, statut: 'revoque' });

    const now = new Date();
    const exp = new Date(now.getTime() + (oldBadge.type === 'temporaire' ? 7 : 365) * 86400 * 1000);
    const newBadge = {
      _id: `BDG-${Date.now().toString().slice(-5)}-${crypto.randomBytes(1).toString('hex').toUpperCase()}`,
      user_id: oldBadge.user_id,
      type: oldBadge.type,
      statut: 'actif',
      date_emission: now,
      date_expiration: exp,
    };

    await db.collection('badges').insertOne(newBadge);
    await syncBadgeToNeo4j(newBadge);
    await audit(req.user.id, 'REPLACE_BADGE', 'badges', `${oldBadge._id}->${newBadge._id}`, getClientIp(req));

    res.status(201).json(newBadge);
  } catch (err) {
    next(err);
  }
});

// ---------- BÂTIMENTS ----------
router.get('/admin/buildings', auth, role('admin'), async (req, res, next) => {
  try {
    const buildings = await db.collection('buildings').find({}).sort({ _id: 1 }).toArray();
    res.json(buildings);
  } catch (err) {
    next(err);
  }
});

router.post('/admin/buildings', auth, role('admin'), async (req, res, next) => {
  try {
    const { _id, nom, niveau_securite, capacite, debut, fin, ville } = req.body || {};
    if (!nom || !VALID_SECURITY_LEVELS.includes(niveau_securite)) {
      return res.status(400).json({ erreur: 'nom et niveau_securite (public|restreint|critique) obligatoires' });
    }
    const id = _id && String(_id).trim() ? String(_id).trim().toUpperCase() : `BAT-${Date.now().toString().slice(-4)}`;
    const existing = await db.collection('buildings').findOne({ _id: id });
    if (existing) {
      return res.status(409).json({ erreur: 'Ce code bâtiment existe déjà' });
    }

    const doc = {
      _id: id,
      nom: String(nom).trim(),
      niveau_securite,
      campus: 'Campus Atlas (fictif)',
      ville: ville ? String(ville).trim() : 'Casablanca',
      capacite: Number(capacite) > 0 ? Number(capacite) : 50,
      horaires: { debut: debut || '07:00', fin: fin || '21:00' },
      exceptions: [],
      zones: [
        {
          zone_id: `${id}-Z1`,
          nom: 'Hall principal',
          niveau: niveau_securite,
          horaires: { debut: debut || '07:00', fin: fin || '21:00' },
          access_points: [
            { id: `AP-${id}-01`, emplacement: 'Entrée principale', actif: true },
          ],
        },
      ],
    };

    await db.collection('buildings').insertOne(doc);
    await syncBuildingToNeo4j(doc);
    await audit(req.user.id, 'CREATE_BUILDING', 'buildings', doc._id, getClientIp(req));

    res.status(201).json(doc);
  } catch (err) {
    next(err);
  }
});

router.patch('/admin/buildings/:id', auth, role('admin'), async (req, res, next) => {
  try {
    const existing = await db.collection('buildings').findOne({ _id: req.params.id });
    if (!existing) {
      return res.status(404).json({ erreur: 'Bâtiment introuvable' });
    }

    const { nom, niveau_securite, capacite, debut, fin } = req.body || {};
    const updates = {};
    if (typeof nom === 'string' && nom.trim()) updates.nom = nom.trim();
    if (typeof niveau_securite === 'string' && VALID_SECURITY_LEVELS.includes(niveau_securite)) {
      updates.niveau_securite = niveau_securite;
    }
    if (Number(capacite) > 0) updates.capacite = Number(capacite);
    if (debut || fin) {
      updates.horaires = {
        debut: debut || existing.horaires?.debut || '07:00',
        fin: fin || existing.horaires?.fin || '21:00',
      };
    }

    await db.collection('buildings').updateOne({ _id: existing._id }, { $set: updates });
    const updated = await db.collection('buildings').findOne({ _id: existing._id });
    await syncBuildingToNeo4j(updated);
    await audit(req.user.id, 'UPDATE_BUILDING', 'buildings', existing._id, getClientIp(req));

    res.json(updated);
  } catch (err) {
    next(err);
  }
});

// ---------- RÈGLES D'ACCÈS ----------
router.get('/admin/rules', auth, role('admin'), async (req, res, next) => {
  try {
    const [rules, buildings] = await Promise.all([
      db.collection('access_rules').find({}).sort({ role: 1, building_id: 1 }).toArray(),
      db.collection('buildings').find({}, { projection: { nom: 1 } }).toArray(),
    ]);
    const bMap = new Map(buildings.map(b => [b._id, b.nom]));
    res.json(rules.map(r => ({ ...r, building_nom: bMap.get(r.building_id) || null })));
  } catch (err) {
    next(err);
  }
});

router.post('/admin/rules', auth, role('admin'), async (req, res, next) => {
  try {
    const { role: targetRole, building_id, jours, debut, fin, niveaux_zone, actif } = req.body || {};
    if (!VALID_ROLES.includes(targetRole) || !building_id) {
      return res.status(400).json({ erreur: 'role valide et building_id obligatoires' });
    }
    const building = await db.collection('buildings').findOne({ _id: String(building_id).trim() });
    if (!building) {
      return res.status(404).json({ erreur: 'Bâtiment introuvable' });
    }

    const ruleId = `R-${targetRole}-${building._id}`;
    const doc = {
      _id: ruleId,
      role: targetRole,
      building_id: building._id,
      jours: Array.isArray(jours) && jours.length ? jours.map(Number) : [1, 2, 3, 4, 5],
      plages: [{ debut: debut || '07:00', fin: fin || '21:00' }],
      niveaux_zone: Array.isArray(niveaux_zone) && niveaux_zone.length ? niveaux_zone : ['public'],
      actif: actif !== false,
    };

    await db.collection('access_rules').updateOne({ _id: ruleId }, { $set: doc }, { upsert: true });
    await syncRuleToNeo4j(doc);
    await audit(req.user.id, 'UPSERT_RULE', 'access_rules', ruleId, getClientIp(req));

    res.status(201).json({ ...doc, building_nom: building.nom });
  } catch (err) {
    next(err);
  }
});

router.patch('/admin/rules/:id', auth, role('admin'), async (req, res, next) => {
  try {
    const existing = await db.collection('access_rules').findOne({ _id: req.params.id });
    if (!existing) {
      return res.status(404).json({ erreur: 'Règle introuvable' });
    }

    const { jours, debut, fin, niveaux_zone, actif } = req.body || {};
    const updates = {};
    if (Array.isArray(jours) && jours.length) updates.jours = jours.map(Number);
    if (debut || fin) {
      const prevPlage = (existing.plages && existing.plages[0]) || {};
      updates.plages = [{ debut: debut || prevPlage.debut || '07:00', fin: fin || prevPlage.fin || '21:00' }];
    }
    if (Array.isArray(niveaux_zone) && niveaux_zone.length) updates.niveaux_zone = niveaux_zone;
    if (typeof actif === 'boolean') updates.actif = actif;

    await db.collection('access_rules').updateOne({ _id: existing._id }, { $set: updates });
    const updated = await db.collection('access_rules').findOne({ _id: existing._id });
    await syncRuleToNeo4j(updated);
    await audit(req.user.id, 'UPDATE_RULE', 'access_rules', existing._id, getClientIp(req));

    res.json(updated);
  } catch (err) {
    next(err);
  }
});

// ---------- SEUILS IA ----------
router.get('/admin/config-ia', auth, role('admin'), async (req, res, next) => {
  try {
    const doc = await db.collection('config_ia').findOne({ _id: 'seuils' });
    res.json(doc || {
      _id: 'seuils',
      double_presence: { vitesse_marche_m_s: 1.4 },
      tentatives_repetees: { max_refus: 3, fenetre_min: 10 },
      pic_frequentation: { z_score: 3 },
    });
  } catch (err) {
    next(err);
  }
});

router.put('/admin/config-ia', auth, role('admin'), async (req, res, next) => {
  try {
    const { vitesse_marche_m_s, max_refus, fenetre_min, z_score } = req.body || {};
    const doc = {
      _id: 'seuils',
      double_presence: { vitesse_marche_m_s: Number(vitesse_marche_m_s) > 0 ? Number(vitesse_marche_m_s) : 1.4 },
      tentatives_repetees: {
        max_refus: Number(max_refus) >= 1 ? Number(max_refus) : 3,
        fenetre_min: Number(fenetre_min) >= 1 ? Number(fenetre_min) : 10,
      },
      pic_frequentation: { z_score: Number(z_score) > 0 ? Number(z_score) : 3 },
    };

    await db.collection('config_ia').updateOne({ _id: 'seuils' }, { $set: doc }, { upsert: true });
    await audit(req.user.id, 'UPDATE_CONFIG_IA', 'config_ia', 'seuils', getClientIp(req));

    res.json(doc);
  } catch (err) {
    next(err);
  }
});

// ---------- JOURNAL D'AUDIT (Admin & Auditeur) ----------
router.get('/audit-logs', auth, role('admin', 'auditeur'), async (req, res, next) => {
  try {
    const filtre = {};
    if (typeof req.query.collection_cible === 'string' && req.query.collection_cible.trim()) {
      filtre.collection_cible = req.query.collection_cible.trim();
    }
    const logs = await db.collection('audit_logs').find(filtre).sort({ timestamp: -1 }).limit(100).toArray();
    const userIds = Array.from(new Set(logs.map(l => l.user_id).filter(Boolean)));
    const users = userIds.length
      ? await db.collection('users').find({ _id: { $in: userIds } }, { projection: { prenom: 1, nom: 1 } }).toArray()
      : [];
    const uMap = new Map(users.map(u => [u._id, `${u.prenom} ${u.nom}`]));

    res.json(logs.map(l => ({ ...l, user_nom: uMap.get(l.user_id) || null })));
  } catch (err) {
    next(err);
  }
});

module.exports = router;
