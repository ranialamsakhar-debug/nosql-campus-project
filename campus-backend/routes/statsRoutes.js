const express = require('express');
const { db, cass } = require('../config/databases');
const { STAFF, auth, role, audit, getClientIp } = require('../middleware/auth');

const router = express.Router();

function sortCountMap(map, keyName, limit = 10) {
  return Array.from(map.entries())
    .map(([k, count]) => ({ [keyName]: k, count }))
    .sort((a, b) => b.count - a.count)
    .slice(0, limit);
}

// Tableau de bord (sécurité & admin)
router.get('/dashboard', auth, role(...STAFF), async (req, res, next) => {
  try {
    const [
      usersActifs,
      badgesActifs,
      buildings,
      pendingRequests,
      allAlerts,
      freqRes,
      refusRes,
    ] = await Promise.all([
      db.collection('users').countDocuments({ actif: true }),
      db.collection('badges').countDocuments({ statut: 'actif' }),
      db.collection('buildings').find({}, { projection: { _id: 1, nom: 1 } }).toArray(),
      db.collection('access_requests').countDocuments({ statut: 'en_attente' }),
      db.collection('alerts').find({}).sort({ timestamp: -1 }).toArray(),
      cass.execute('SELECT building_id, total FROM frequentation_par_heure'),
      cass.execute('SELECT badge_id FROM refus_by_badge'),
    ]);

    const buildingMap = new Map(buildings.map(b => [b._id, b.nom]));

    let nouvelle = 0;
    let traitee = 0;
    let ignoree = 0;
    let critiqueNouvelle = 0;
    const criticalAlertsRaw = [];

    for (const a of allAlerts) {
      if (a.status === 'nouvelle') nouvelle += 1;
      else if (a.status === 'traitee') traitee += 1;
      else if (a.status === 'ignoree') ignoree += 1;

      if (a.severity === 'critique') {
        if (a.status === 'nouvelle') critiqueNouvelle += 1;
        if (criticalAlertsRaw.length < 5) {
          criticalAlertsRaw.push({
            _id: a._id,
            type: a.type,
            severity: a.severity,
            status: a.status,
            building_id: a.building_id,
            building_nom: buildingMap.get(a.building_id) || null,
            badge_id: a.badge_id,
            timestamp: a.timestamp,
            description: a.description,
          });
        }
      }
    }

    let totalPassagesAutorises = 0;
    const byBuilding = new Map();
    for (const row of freqRes.rows) {
      const cnt = Number(row.total) || 0;
      totalPassagesAutorises += cnt;
      byBuilding.set(row.building_id, (byBuilding.get(row.building_id) || 0) + cnt);
    }

    const topBuildings = Array.from(byBuilding.entries())
      .map(([building_id, total]) => ({
        building_id,
        building_nom: buildingMap.get(building_id) || building_id,
        total,
      }))
      .sort((a, b) => b.total - a.total)
      .slice(0, 5);

    res.json({
      users_actifs: usersActifs,
      badges_actifs: badgesActifs,
      buildings_count: buildings.length,
      pending_requests: pendingRequests,
      total_passages_autorises: totalPassagesAutorises,
      total_refus: refusRes.rows.length,
      alerts_summary: {
        total: allAlerts.length,
        nouvelle,
        traitee,
        ignoree,
        critique_nouvelle: critiqueNouvelle,
      },
      critical_alerts: criticalAlertsRaw,
      top_buildings: topBuildings,
    });
  } catch (err) {
    next(err);
  }
});

// Rapport mensuel (admin, sécurité, auditeur)
router.get('/reports/monthly', auth, role('admin', 'security_agent', 'auditeur'), async (req, res, next) => {
  try {
    const mois = typeof req.query.mois === 'string' && /^\d{4}-\d{2}$/.test(req.query.mois.trim())
      ? req.query.mois.trim()
      : '2026-12';

    const [buildings, allAlerts, freqRes, refusRes] = await Promise.all([
      db.collection('buildings').find({}, { projection: { _id: 1, nom: 1 } }).toArray(),
      db.collection('alerts').find({}).toArray(),
      cass.execute('SELECT building_id, jour, total FROM frequentation_par_heure'),
      cass.execute('SELECT jour, motif FROM refus_by_badge'),
    ]);

    const buildingMap = new Map(buildings.map(b => [b._id, b.nom]));

    let totalAutorises = 0;
    const byBuilding = new Map();
    for (const row of freqRes.rows) {
      if (!String(row.jour).startsWith(mois)) continue;
      const cnt = Number(row.total) || 0;
      totalAutorises += cnt;
      byBuilding.set(row.building_id, (byBuilding.get(row.building_id) || 0) + cnt);
    }

    let totalRefus = 0;
    const byMotif = new Map();
    for (const row of refusRes.rows) {
      if (!String(row.jour).startsWith(mois)) continue;
      totalRefus += 1;
      const m = row.motif || 'inconnu';
      byMotif.set(m, (byMotif.get(m) || 0) + 1);
    }

    const totalAll = totalAutorises + totalRefus;
    const tauxRefusPct = totalAll > 0 ? Number(((totalRefus * 100) / totalAll).toFixed(1)) : 0;

    const monthAlerts = allAlerts.filter(a => {
      if (!a.timestamp) return false;
      return new Date(a.timestamp).toISOString().slice(0, 7) === mois;
    });
    const alertsByType = new Map();
    const alertsBySeverity = new Map();
    for (const a of monthAlerts) {
      alertsByType.set(a.type || 'autre', (alertsByType.get(a.type || 'autre') || 0) + 1);
      alertsBySeverity.set(a.severity || 'faible', (alertsBySeverity.get(a.severity || 'faible') || 0) + 1);
    }

    const topBuildings = Array.from(byBuilding.entries())
      .map(([building_id, total]) => ({
        building_id,
        building_nom: buildingMap.get(building_id) || building_id,
        total,
      }))
      .sort((a, b) => b.total - a.total)
      .slice(0, 8);

    await audit(req.user.id, 'VIEW_MONTHLY_REPORT', 'reports', mois, getClientIp(req));

    res.json({
      mois,
      total_autorises: totalAutorises,
      total_refus: totalRefus,
      taux_refus_pct: tauxRefusPct,
      refus_par_motif: sortCountMap(byMotif, 'motif'),
      top_buildings: topBuildings,
      alerts_total: monthAlerts.length,
      alerts_par_type: sortCountMap(alertsByType, 'type'),
      alerts_par_severite: sortCountMap(alertsBySeverity, 'severity'),
    });
  } catch (err) {
    next(err);
  }
});

module.exports = router;
