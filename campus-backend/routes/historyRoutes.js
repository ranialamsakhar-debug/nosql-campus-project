const express = require('express');
const { db, cass } = require('../config/databases');
const { STAFF, auth, role, audit, getClientIp } = require('../middleware/auth');

const router = express.Router();

async function enrichBuildingNames(rows) {
  if (!rows.length) return [];
  const buildingIds = Array.from(new Set(rows.map(r => r.building_id).filter(Boolean)));
  const userIds = Array.from(new Set(rows.map(r => r.user_id).filter(Boolean)));

  const [buildings, users] = await Promise.all([
    buildingIds.length
      ? db.collection('buildings').find({ _id: { $in: buildingIds } }, { projection: { nom: 1 } }).toArray()
      : [],
    userIds.length
      ? db.collection('users').find({ _id: { $in: userIds } }, { projection: { prenom: 1, nom: 1 } }).toArray()
      : [],
  ]);

  const bMap = new Map(buildings.map(b => [b._id, b.nom]));
  const uMap = new Map(users.map(u => [u._id, `${u.prenom} ${u.nom}`]));

  return rows.map(row => ({
    ...row,
    building_nom: row.building_id ? (bMap.get(row.building_id) || null) : null,
    user_nom: row.user_id ? (uMap.get(row.user_id) || null) : null,
  }));
}

// Cassandra : historique (chacun le sien ; sécurité et admin peuvent choisir userId)
router.get('/history', auth, async (req, res, next) => {
  try {
    const cible = STAFF.includes(req.user.role) && typeof req.query.userId === 'string' && req.query.userId.trim()
      ? req.query.userId.trim()
      : req.user.id;
    const mois = typeof req.query.mois === 'string' && req.query.mois.trim()
      ? req.query.mois.trim()
      : '2026-12';
    const r = await cass.execute(
      'SELECT ts, badge_id, building_id, access_point_id, direction, result, motif FROM access_logs_by_user WHERE user_id=? AND mois=? LIMIT 100',
      [cible, mois],
      { prepare: true }
    );
    if (cible !== req.user.id) {
      await audit(req.user.id, 'VIEW_HISTORY', 'access_logs', cible, getClientIp(req));
    }
    res.json(await enrichBuildingNames(r.rows));
  } catch (err) {
    next(err);
  }
});

// Cassandra : recherche de passages pour sécurité & admin (par building_id+jour, badge_id+jour, ou user_id+mois)
router.get('/access-logs', auth, role(...STAFF), async (req, res, next) => {
  try {
    const { building_id, badge_id, user_id, jour, mois } = req.query;
    const targetDay = typeof jour === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(jour.trim())
      ? jour.trim()
      : '2026-12-11';
    const targetMonth = typeof mois === 'string' && /^\d{4}-\d{2}$/.test(mois.trim())
      ? mois.trim()
      : '2026-12';

    let rows = [];
    let auditTarget = '';

    if (typeof badge_id === 'string' && badge_id.trim()) {
      const id = badge_id.trim();
      const r = await cass.execute(
        'SELECT ts, badge_id, user_id, building_id, access_point_id, direction, result, motif FROM access_logs_by_badge WHERE badge_id=? AND jour=? LIMIT 100',
        [id, targetDay],
        { prepare: true }
      );
      rows = r.rows;
      auditTarget = `${id}@${targetDay}`;
    } else if (typeof user_id === 'string' && user_id.trim()) {
      const id = user_id.trim();
      const r = await cass.execute(
        'SELECT ts, badge_id, building_id, access_point_id, direction, result, motif FROM access_logs_by_user WHERE user_id=? AND mois=? LIMIT 100',
        [id, targetMonth],
        { prepare: true }
      );
      rows = r.rows.map(x => ({ ...x, user_id: id }));
      auditTarget = `${id}@${targetMonth}`;
    } else if (typeof building_id === 'string' && building_id.trim()) {
      const id = building_id.trim();
      const r = await cass.execute(
        'SELECT ts, badge_id, user_id, building_id, access_point_id, direction, result, motif FROM access_logs_by_building WHERE building_id=? AND jour=? LIMIT 100',
        [id, targetDay],
        { prepare: true }
      );
      rows = r.rows;
      auditTarget = `${id}@${targetDay}`;
    } else {
      return res.status(400).json({
        erreur: 'Précisez au moins un critère : building_id, badge_id ou user_id',
      });
    }

    await audit(req.user.id, 'SEARCH_ACCESS_LOGS', 'access_logs', auditTarget, getClientIp(req));
    res.json(await enrichBuildingNames(rows));
  } catch (err) {
    next(err);
  }
});

module.exports = router;
