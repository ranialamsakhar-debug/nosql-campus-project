const crypto = require('crypto');
const cassandra = require('cassandra-driver');
const neo4j = require('neo4j-driver');
const { db, cass, graph } = require('../config/databases');

function toNum(val) {
  return neo4j.isInt(val) ? val.toNumber() : Number(val);
}

async function getThresholds() {
  const doc = await db.collection('config_ia').findOne({ _id: 'seuils' });
  return {
    vitesse_marche_m_s: doc?.double_presence?.vitesse_marche_m_s ?? 1.4,
    max_refus: doc?.tentatives_repetees?.max_refus ?? 3,
    fenetre_min: doc?.tentatives_repetees?.fenetre_min ?? 10,
    z_score: doc?.pic_frequentation?.z_score ?? 3,
  };
}

async function createAlert({ type, severity, badgeId, userId, buildingId, ts, description, eventIds }) {
  const alertId = `ALT-${Date.now()}-${crypto.randomBytes(2).toString('hex')}`;
  const alertDoc = {
    _id: alertId,
    type,
    severity,
    badge_id: badgeId,
    user_id: userId,
    building_id: buildingId,
    timestamp: ts,
    description,
    event_ids: eventIds,
    status: 'nouvelle',
    handled_by: null,
    handled_at: null,
  };

  await db.collection('alerts').insertOne(alertDoc);

  await graph.executeQuery(
    `CREATE (a:Alerte {id: $id, type: $type, severity: $severity})
     WITH a
     MATCH (b:Badge {id: $badgeId})
     MERGE (a)-[:CONCERNE]->(b)`,
    { id: alertId, type, severity, badgeId }
  );

  return alertDoc;
}

async function detectAnomalies(passage) {
  const {
    event_id,
    ts,
    jourStr,
    badge,
    user,
    building,
    result,
    motif,
  } = passage;

  const userId = user ? user._id : badge.user_id;
  const thresholds = await getThresholds();
  const localJour = cassandra.types.LocalDate.fromString(jourStr);
  const createdAlerts = [];

  // 1. Accès hors horaires
  if (result === 'refuse' && motif === 'hors_horaire') {
    const alert = await createAlert({
      type: 'hors_horaire',
      severity: 'moyenne',
      badgeId: badge._id,
      userId,
      buildingId: building._id,
      ts,
      description: `Tentative d'accès hors horaire sur ${building._id} (${building.nom})`,
      eventIds: [event_id],
    });
    createdAlerts.push(alert);
  }

  // 2. Tentatives répétées (> max_refus en fenetre_min minutes)
  if (result === 'refuse') {
    const refusRes = await cass.execute(
      'SELECT ts, event_id, motif FROM refus_by_badge WHERE badge_id=? AND jour=?',
      [badge._id, localJour],
      { prepare: true }
    );
    const windowMs = thresholds.fenetre_min * 60 * 1000;
    const recentRefus = refusRes.rows.filter(r => {
      const diff = ts.getTime() - new Date(r.ts).getTime();
      return diff >= 0 && diff <= windowMs;
    });
    if (recentRefus.length > thresholds.max_refus) {
      const alert = await createAlert({
        type: 'tentatives_repetees',
        severity: 'critique',
        badgeId: badge._id,
        userId,
        buildingId: building._id,
        ts,
        description: `${recentRefus.length} refus en ${thresholds.fenetre_min} minutes (${motif || 'refus'})`,
        eventIds: recentRefus.map(r => String(r.event_id)),
      });
      createdAlerts.push(alert);
    }
  }

  // Règles sur passages autorisés
  if (result === 'autorise') {
    const badgeLogs = await cass.execute(
      'SELECT ts, event_id, building_id, result FROM access_logs_by_badge WHERE badge_id=? AND jour=?',
      [badge._id, localJour],
      { prepare: true }
    );
    const previousAuthorized = badgeLogs.rows
      .filter(r => r.result === 'autorise' && String(r.event_id) !== event_id && new Date(r.ts).getTime() <= ts.getTime())
      .sort((a, b) => new Date(b.ts).getTime() - new Date(a.ts).getTime());

    const prevOtherBuilding = previousAuthorized.find(r => r.building_id && r.building_id !== building._id);
    let doublePresenceDetected = false;

    // 3. Double présence (temps de marche RELIE_A dans Neo4j)
    if (prevOtherBuilding) {
      const elapsedSec = (ts.getTime() - new Date(prevOtherBuilding.ts).getTime()) / 1000;
      const relRes = await graph.executeQuery(
        `MATCH (b1:Batiment {id: $b1})-[r:RELIE_A]-(b2:Batiment {id: $b2})
         RETURN r.distance_m AS distance_m, r.temps_sec AS temps_sec LIMIT 1`,
        { b1: prevOtherBuilding.building_id, b2: building._id }
      );
      if (relRes.records.length) {
        const rec = relRes.records[0].toObject();
        const tempsSec = rec.temps_sec != null
          ? toNum(rec.temps_sec)
          : toNum(rec.distance_m) / thresholds.vitesse_marche_m_s;
        if (elapsedSec >= 0 && elapsedSec < tempsSec) {
          doublePresenceDetected = true;
          const alert = await createAlert({
            type: 'double_presence',
            severity: 'elevee',
            badgeId: badge._id,
            userId,
            buildingId: building._id,
            ts,
            description: `Même badge sur ${prevOtherBuilding.building_id} puis ${building._id} en ${Math.round(elapsedSec)} secondes : parcours impossible`,
            eventIds: [String(prevOtherBuilding.event_id), event_id],
          });
          createdAlerts.push(alert);
        }
      }
    }

    // 4. Parcours inhabituel (TRAJET_HABITUEL dans Neo4j)
    if (prevOtherBuilding && !doublePresenceDetected) {
      const hasHabits = await graph.executeQuery(
        `MATCH (:Batiment)-[r:TRAJET_HABITUEL {user_id: $userId}]->(:Batiment)
         RETURN count(r) AS total`,
        { userId }
      );
      const totalHabits = hasHabits.records.length ? toNum(hasHabits.records[0].get('total')) : 0;
      if (totalHabits > 0) {
        const matchHabit = await graph.executeQuery(
          `MATCH (:Batiment {id: $b1})-[r:TRAJET_HABITUEL {user_id: $userId}]->(:Batiment {id: $b2})
           RETURN r LIMIT 1`,
          { b1: prevOtherBuilding.building_id, b2: building._id, userId }
        );
        if (!matchHabit.records.length) {
          const alert = await createAlert({
            type: 'parcours_inhabituel',
            severity: 'faible',
            badgeId: badge._id,
            userId,
            buildingId: building._id,
            ts,
            description: `Trajet ${prevOtherBuilding.building_id} > ${building._id} absent des trajets habituels`,
            eventIds: [String(prevOtherBuilding.event_id), event_id],
          });
          createdAlerts.push(alert);
        }
      }
    }

    // 5. Pic de fréquentation (z-score)
    const heure = ts.getUTCHours();
    const freqRes = await cass.execute(
      'SELECT jour, heure, total FROM frequentation_par_heure WHERE building_id=? ALLOW FILTERING',
      [building._id],
      { prepare: true }
    );
    const counts = freqRes.rows.map(r => Number(r.total));
    const currentRow = freqRes.rows.find(r => String(r.jour) === jourStr && Number(r.heure) === heure);
    const currentCount = currentRow ? Number(currentRow.total) : 1;

    if (counts.length >= 5) {
      const mean = counts.reduce((sum, v) => sum + v, 0) / counts.length;
      const variance = counts.reduce((sum, v) => sum + (v - mean) ** 2, 0) / counts.length;
      const stdDev = Math.sqrt(variance);
      if (stdDev > 0) {
        const z = (currentCount - mean) / stdDev;
        if (z >= thresholds.z_score) {
          const alert = await createAlert({
            type: 'pic_frequentation',
            severity: 'elevee',
            badgeId: badge._id,
            userId,
            buildingId: building._id,
            ts,
            description: `Pic de fréquentation sur ${building._id} (${currentCount} passages/h, z-score ${z.toFixed(1)})`,
            eventIds: [event_id],
          });
          createdAlerts.push(alert);
        }
      }
    }
  }

  return createdAlerts;
}

module.exports = {
  detectAnomalies,
};
