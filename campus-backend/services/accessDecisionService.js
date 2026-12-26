const cassandra = require('cassandra-driver');
const { db, cass, graph } = require('../config/databases');

function pad2(n) {
  return String(n).padStart(2, '0');
}

function toUtcHhMm(date) {
  return `${pad2(date.getUTCHours())}:${pad2(date.getUTCMinutes())}`;
}

function toUtcIsoDay(date) {
  const day = date.getUTCDay(); // 0=dimanche..6=samedi
  return day === 0 ? 7 : day; // 1=lundi..7=dimanche
}

function isWithinTimeRange(hhmm, debut, fin) {
  if (!debut || !fin) return true;
  return hhmm >= debut && hhmm <= fin;
}

function findAccessPointLocation(buildings, accessPointId) {
  for (const building of buildings) {
    const zones = Array.isArray(building.zones) ? building.zones : [];
    for (const zone of zones) {
      const aps = Array.isArray(zone.access_points) ? zone.access_points : [];
      for (const ap of aps) {
        if (ap.id === accessPointId) {
          return { building, zone, accessPoint: ap };
        }
      }
    }
  }
  return null;
}

async function hasApprovedExceptionalAccess(userId, buildingId, now) {
  const approved = await db.collection('access_requests')
    .find({ user_id: userId, building_id: buildingId, statut: 'approuvee' })
    .toArray();
  const isoNow = now.toISOString().slice(0, 16).replace('T', ' ');
  return approved.some(req => {
    const start = String(req.date_debut || '').slice(0, 16).replace('T', ' ');
    const end = String(req.date_fin || '').slice(0, 16).replace('T', ' ');
    return start && end && isoNow >= start && isoNow <= end;
  });
}

async function checkAntiPassback(badgeId, jourStr, buildingId, direction) {
  const res = await cass.execute(
    'SELECT ts, building_id, direction, result FROM access_logs_by_badge WHERE badge_id=? AND jour=?',
    [badgeId, cassandra.types.LocalDate.fromString(jourStr)],
    { prepare: true }
  );
  const authorizedInBuilding = res.rows
    .filter(r => r.building_id === buildingId && r.result === 'autorise')
    .sort((a, b) => new Date(a.ts).getTime() - new Date(b.ts).getTime());

  if (!authorizedInBuilding.length) return false;
  const last = authorizedInBuilding[authorizedInBuilding.length - 1];
  return last.direction === direction;
}

async function evaluateAndRecordAccess({ badge_id, access_point_id, direction, timestamp }) {
  if (!['entree', 'sortie'].includes(direction)) {
    const err = new Error('direction doit être entree ou sortie');
    err.status = 400;
    throw err;
  }

  const now = timestamp ? new Date(timestamp) : new Date();
  if (Number.isNaN(now.getTime())) {
    const err = new Error('Horodatage invalide');
    err.status = 400;
    throw err;
  }

  const [badge, allBuildings] = await Promise.all([
    db.collection('badges').findOne({ _id: badge_id }),
    db.collection('buildings').find({}).toArray(),
  ]);

  if (!badge) {
    const err = new Error('Badge introuvable');
    err.status = 404;
    throw err;
  }

  const location = findAccessPointLocation(allBuildings, access_point_id);
  if (!location) {
    const err = new Error('Point d\'accès introuvable');
    err.status = 404;
    throw err;
  }

  const { building, zone, accessPoint } = location;
  const user = await db.collection('users').findOne({ _id: badge.user_id });

  const jourStr = now.toISOString().slice(0, 10);
  const moisStr = jourStr.slice(0, 7);
  const hhmm = toUtcHhMm(now);
  const isoDay = toUtcIsoDay(now);

  let result = 'autorise';
  let motif = null;

  // 1. Vérifications état matériel / badge / utilisateur
  if (!accessPoint.actif) {
    result = 'refuse';
    motif = 'point_acces_inactif';
  } else if (badge.statut === 'perdu') {
    result = 'refuse';
    motif = 'badge_perdu';
  } else if (badge.statut === 'revoque') {
    result = 'refuse';
    motif = 'badge_revoque';
  } else if (badge.statut !== 'actif') {
    result = 'refuse';
    motif = 'badge_inactif';
  } else if (badge.date_expiration && new Date(badge.date_expiration).getTime() < now.getTime()) {
    result = 'refuse';
    motif = 'badge_expire';
  } else if (!user || !user.actif) {
    result = 'refuse';
    motif = 'utilisateur_inactif';
  }

  // 2. Exceptions / jours fériés du bâtiment
  if (result === 'autorise') {
    const exceptions = Array.isArray(building.exceptions) ? building.exceptions : [];
    const closedEx = exceptions.find(ex => {
      if (!ex || !ex.ferme || !ex.date) return false;
      return new Date(ex.date).toISOString().slice(0, 10) === jourStr;
    });
    if (closedEx) {
      result = 'refuse';
      motif = 'jour_ferie';
    }
  }

  // 3. Règles d'accès, horaires bâtiment/zone, ou demande exceptionnelle approuvée
  if (result === 'autorise') {
    const exceptionalOk = await hasApprovedExceptionalAccess(user._id, building._id, now);
    if (!exceptionalOk) {
      const buildingHoursOk = !building.horaires || isWithinTimeRange(hhmm, building.horaires.debut, building.horaires.fin);
      const zoneHoursOk = !zone.horaires || isWithinTimeRange(hhmm, zone.horaires.debut, zone.horaires.fin);

      const rules = await db.collection('access_rules')
        .find({ role: user.role, building_id: building._id, actif: true })
        .toArray();

      if (!rules.length) {
        result = 'refuse';
        motif = 'aucune_regle';
      } else {
        const dayRules = rules.filter(r => Array.isArray(r.jours) && r.jours.includes(isoDay));
        const zoneRules = dayRules.filter(r => Array.isArray(r.niveaux_zone) && r.niveaux_zone.includes(zone.niveau));
        const timeRules = zoneRules.filter(r =>
          Array.isArray(r.plages) && r.plages.some(p => isWithinTimeRange(hhmm, p.debut, p.fin))
        );

        if (!dayRules.length) {
          result = 'refuse';
          motif = 'jour_non_autorise';
        } else if (!zoneRules.length) {
          result = 'refuse';
          motif = 'niveau_zone_interdit';
        } else if (!timeRules.length || !buildingHoursOk || !zoneHoursOk) {
          result = 'refuse';
          motif = 'hors_horaire';
        }
      }
    }
  }

  // 4. Anti-passback
  if (result === 'autorise') {
    const passbackViolation = await checkAntiPassback(badge._id, jourStr, building._id, direction);
    if (passbackViolation) {
      result = 'refuse';
      motif = 'anti_passback';
    }
  }

  // 5. Écriture dans les tables Cassandra
  const eventId = cassandra.types.Uuid.random();
  const localJour = cassandra.types.LocalDate.fromString(jourStr);
  const userId = user ? user._id : badge.user_id;

  await Promise.all([
    cass.execute(
      `INSERT INTO access_logs_by_badge
       (badge_id, jour, ts, event_id, access_point_id, building_id, direction, motif, result, user_id)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [badge._id, localJour, now, eventId, accessPoint.id, building._id, direction, motif, result, userId],
      { prepare: true }
    ),
    cass.execute(
      `INSERT INTO access_logs_by_building
       (building_id, jour, ts, event_id, access_point_id, badge_id, direction, motif, result, user_id)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [building._id, localJour, now, eventId, accessPoint.id, badge._id, direction, motif, result, userId],
      { prepare: true }
    ),
    cass.execute(
      `INSERT INTO access_logs_by_user
       (user_id, mois, ts, event_id, access_point_id, badge_id, building_id, direction, motif, result)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [userId, moisStr, now, eventId, accessPoint.id, badge._id, building._id, direction, motif, result],
      { prepare: true }
    ),
  ]);

  if (result === 'refuse') {
    await cass.execute(
      `INSERT INTO refus_by_badge
       (badge_id, jour, ts, event_id, access_point_id, motif)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [badge._id, localJour, now, eventId, accessPoint.id, motif],
      { prepare: true }
    );
  } else {
    const heure = now.getUTCHours();
    await cass.execute(
      'UPDATE frequentation_par_heure SET total = total + 1 WHERE building_id = ? AND jour = ? AND heure = ?',
      [building._id, localJour, heure],
      { prepare: true }
    );

    await graph.executeQuery(
      `MATCH (b:Badge {id: $badgeId}), (pa:PointAcces {id: $apId})
       CREATE (b)-[:A_PASSE {event_id: $eventId, ts: datetime($ts)}]->(pa)`,
      { badgeId: badge._id, apId: accessPoint.id, eventId: eventId.toString(), ts: now.toISOString() }
    );
  }

  return {
    event_id: eventId.toString(),
    ts: now,
    jourStr,
    badge,
    user,
    building,
    zone,
    accessPoint,
    direction,
    result,
    motif,
  };
}

module.exports = {
  evaluateAndRecordAccess,
};
