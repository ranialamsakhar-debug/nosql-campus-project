const express = require('express');
const cassandra = require('cassandra-driver');
const { db, cass } = require('../config/databases');
const { STAFF, auth, role, audit, getClientIp } = require('../middleware/auth');
const { evaluateAndRecordAccess } = require('../services/accessDecisionService');
const { detectAnomalies } = require('../services/anomalyDetectionService');

const router = express.Router();

// Options pour alimenter les listes déroulantes du simulateur (badges + points d'accès)
router.get('/simulator/options', auth, role(...STAFF), async (req, res, next) => {
  try {
    const [badges, users, buildings] = await Promise.all([
      db.collection('badges').find({}).sort({ _id: 1 }).toArray(),
      db.collection('users').find({}, { projection: { prenom: 1, nom: 1, role: 1, actif: 1 } }).toArray(),
      db.collection('buildings').find({}).sort({ _id: 1 }).toArray(),
    ]);

    const userMap = new Map(users.map(u => [u._id, u]));
    const badgeOptions = badges.map(b => {
      const u = userMap.get(b.user_id);
      return {
        id: b._id,
        user_id: b.user_id,
        user_nom: u ? `${u.prenom} ${u.nom}` : b.user_id,
        role: u ? u.role : '',
        type: b.type,
        statut: b.statut,
      };
    });

    const accessPoints = [];
    for (const b of buildings) {
      const zones = Array.isArray(b.zones) ? b.zones : [];
      for (const z of zones) {
        const aps = Array.isArray(z.access_points) ? z.access_points : [];
        for (const ap of aps) {
          accessPoints.push({
            id: ap.id,
            emplacement: ap.emplacement,
            actif: ap.actif,
            building_id: b._id,
            building_nom: b.nom,
            zone_id: z.zone_id,
            zone_nom: z.nom,
            niveau: z.niveau,
          });
        }
      }
    }

    res.json({ badges: badgeOptions, access_points: accessPoints });
  } catch (err) {
    next(err);
  }
});

// Simulateur de lecteur : décision d'accès + écriture Cassandra/Neo4j + détection d'anomalies
router.post('/access', auth, role(...STAFF), async (req, res, next) => {
  try {
    const { badge_id, access_point_id, direction, timestamp } = req.body || {};
    if (typeof badge_id !== 'string' || !badge_id.trim() ||
        typeof access_point_id !== 'string' || !access_point_id.trim()) {
      return res.status(400).json({ erreur: 'badge_id et access_point_id sont obligatoires' });
    }

    const passage = await evaluateAndRecordAccess({
      badge_id: badge_id.trim(),
      access_point_id: access_point_id.trim(),
      direction: typeof direction === 'string' && direction.trim() ? direction.trim() : 'entree',
      timestamp: typeof timestamp === 'string' && timestamp.trim() ? timestamp.trim() : null,
    });

    const alertsCreated = await detectAnomalies(passage);

    await audit(
      req.user.id,
      'SIMULATE_ACCESS',
      'access_logs',
      `${passage.badge._id}@${passage.accessPoint.id}`,
      getClientIp(req)
    );

    res.json({
      event_id: passage.event_id,
      ts: passage.ts.toISOString(),
      badge_id: passage.badge._id,
      user_id: passage.user ? passage.user._id : passage.badge.user_id,
      user_nom: passage.user ? `${passage.user.prenom} ${passage.user.nom}` : passage.badge.user_id,
      building_id: passage.building._id,
      building_nom: passage.building.nom,
      zone_nom: passage.zone.nom,
      access_point_id: passage.accessPoint.id,
      direction: passage.direction,
      result: passage.result,
      motif: passage.motif,
      alerts_created: alertsCreated,
    });
  } catch (err) {
    next(err);
  }
});

// Liste d'évacuation : personnes actuellement présentes (dernière action autorisée = entree)
router.get('/evacuation/:buildingId', auth, role(...STAFF), async (req, res, next) => {
  try {
    const buildingId = req.params.buildingId;
    const building = await db.collection('buildings').findOne(
      { _id: buildingId },
      { projection: { _id: 1, nom: 1, capacite: 1 } }
    );
    if (!building) {
      return res.status(404).json({ erreur: 'Bâtiment introuvable' });
    }

    const jour = typeof req.query.jour === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(req.query.jour.trim())
      ? req.query.jour.trim()
      : new Date().toISOString().slice(0, 10);

    const logRes = await cass.execute(
      'SELECT ts, badge_id, user_id, access_point_id, direction, result FROM access_logs_by_building WHERE building_id=? AND jour=?',
      [buildingId, cassandra.types.LocalDate.fromString(jour)],
      { prepare: true }
    );

    const sortedAuthorized = logRes.rows
      .filter(r => r.result === 'autorise')
      .sort((a, b) => new Date(a.ts).getTime() - new Date(b.ts).getTime());

    const lastByUser = new Map();
    for (const row of sortedAuthorized) {
      const key = row.user_id || row.badge_id;
      lastByUser.set(key, row);
    }

    const presentRows = Array.from(lastByUser.values()).filter(r => r.direction === 'entree');
    const userIds = Array.from(new Set(presentRows.map(r => r.user_id).filter(Boolean)));
    const users = userIds.length
      ? await db.collection('users').find({ _id: { $in: userIds } }, { projection: { prenom: 1, nom: 1, role: 1, departement: 1 } }).toArray()
      : [];
    const userMap = new Map(users.map(u => [u._id, u]));

    const occupants = presentRows.map(r => {
      const u = userMap.get(r.user_id);
      return {
        user_id: r.user_id,
        user_nom: u ? `${u.prenom} ${u.nom}` : r.user_id,
        role: u ? u.role : '',
        departement: u ? (u.departement || '') : '',
        badge_id: r.badge_id,
        access_point_id: r.access_point_id,
        entered_at: r.ts,
      };
    });

    await audit(req.user.id, 'VIEW_EVACUATION', 'buildings', `${buildingId}@${jour}`, getClientIp(req));

    res.json({
      building_id: building._id,
      building_nom: building.nom,
      capacite: building.capacite || 0,
      jour,
      total_present: occupants.length,
      occupants,
    });
  } catch (err) {
    next(err);
  }
});

module.exports = router;
