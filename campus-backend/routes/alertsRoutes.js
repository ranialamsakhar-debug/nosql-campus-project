const express = require('express');
const { db } = require('../config/databases');
const { STAFF, auth, role, audit, getClientIp } = require('../middleware/auth');

const router = express.Router();

const ALLOWED_STATUSES = ['nouvelle', 'traitee', 'ignoree'];
const ALLOWED_SEVERITIES = ['faible', 'moyenne', 'elevee', 'critique'];
const ALLOWED_TYPES = [
  'double_presence',
  'hors_horaire',
  'tentatives_repetees',
  'parcours_inhabituel',
  'pic_frequentation',
];

async function enrichAlerts(alerts) {
  if (!alerts.length) return [];

  const userIds = new Set();
  const buildingIds = new Set();
  for (const a of alerts) {
    if (a.user_id) userIds.add(a.user_id);
    if (a.handled_by) userIds.add(a.handled_by);
    if (a.building_id) buildingIds.add(a.building_id);
  }

  const [users, buildings] = await Promise.all([
    userIds.size
      ? db.collection('users').find({ _id: { $in: Array.from(userIds) } }, { projection: { prenom: 1, nom: 1, email: 1 } }).toArray()
      : [],
    buildingIds.size
      ? db.collection('buildings').find({ _id: { $in: Array.from(buildingIds) } }, { projection: { nom: 1 } }).toArray()
      : [],
  ]);

  const userMap = new Map(users.map(u => [u._id, u]));
  const buildingMap = new Map(buildings.map(b => [b._id, b.nom]));

  return alerts.map(a => {
    const targetUser = a.user_id ? userMap.get(a.user_id) : null;
    const handler = a.handled_by ? userMap.get(a.handled_by) : null;
    return {
      ...a,
      user_nom: targetUser ? `${targetUser.prenom} ${targetUser.nom}` : null,
      user_email: targetUser ? targetUser.email : null,
      building_nom: a.building_id ? (buildingMap.get(a.building_id) || null) : null,
      handled_by_nom: handler ? `${handler.prenom} ${handler.nom}` : null,
    };
  });
}

// MongoDB : liste des alertes avec filtres (sécurité et admin)
router.get('/alerts', auth, role(...STAFF), async (req, res, next) => {
  try {
    const filtre = {};
    if (typeof req.query.status === 'string' && ALLOWED_STATUSES.includes(req.query.status.trim())) {
      filtre.status = req.query.status.trim();
    }
    if (typeof req.query.severity === 'string' && ALLOWED_SEVERITIES.includes(req.query.severity.trim())) {
      filtre.severity = req.query.severity.trim();
    }
    if (typeof req.query.type === 'string' && ALLOWED_TYPES.includes(req.query.type.trim())) {
      filtre.type = req.query.type.trim();
    }
    if (typeof req.query.building_id === 'string' && req.query.building_id.trim()) {
      filtre.building_id = req.query.building_id.trim();
    }

    const alerts = await db.collection('alerts').find(filtre).sort({ timestamp: -1 }).limit(100).toArray();
    res.json(await enrichAlerts(alerts));
  } catch (err) {
    next(err);
  }
});

// MongoDB : détail d'une alerte (sécurité et admin)
router.get('/alerts/:id', auth, role(...STAFF), async (req, res, next) => {
  try {
    const alert = await db.collection('alerts').findOne({ _id: req.params.id });
    if (!alert) {
      return res.status(404).json({ erreur: 'Alerte introuvable' });
    }
    const [enriched] = await enrichAlerts([alert]);
    res.json(enriched);
  } catch (err) {
    next(err);
  }
});

// MongoDB : traiter ou ignorer une alerte
router.patch('/alerts/:id', auth, role(...STAFF), async (req, res, next) => {
  try {
    const status = req.body && req.body.status;
    if (!['traitee', 'ignoree'].includes(status)) {
      return res.status(400).json({ erreur: 'status : traitee ou ignoree' });
    }
    const handledAt = new Date();
    const r = await db.collection('alerts').updateOne(
      { _id: req.params.id },
      { $set: { status, handled_by: req.user.id, handled_at: handledAt } }
    );
    if (!r.matchedCount) {
      return res.status(404).json({ erreur: 'Alerte introuvable' });
    }
    await audit(req.user.id, 'HANDLE_ALERT', 'alerts', req.params.id, getClientIp(req));
    res.json({ ok: true, status, handled_by: req.user.id, handled_at: handledAt });
  } catch (err) {
    next(err);
  }
});

module.exports = router;
