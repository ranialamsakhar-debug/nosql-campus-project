const { graph } = require('../config/databases');

async function syncUserToNeo4j(user) {
  const fullName = `${user.prenom || ''} ${user.nom || ''}`.trim();
  await graph.executeQuery(
    `MERGE (u:Utilisateur {id: $id})
     SET u.nom = $nom, u.role = $role, u.actif = $actif
     WITH u
     OPTIONAL MATCH (u)-[old:MEMBRE_DE]->(:Groupe)
     DELETE old
     WITH u
     MERGE (g:Groupe {id: $role})
     ON CREATE SET g.nom = $role
     MERGE (u)-[:MEMBRE_DE]->(g)`,
    { id: user._id, nom: fullName, role: user.role, actif: Boolean(user.actif) }
  );
}

async function syncBadgeToNeo4j(badge) {
  await graph.executeQuery(
    `MERGE (b:Badge {id: $id})
     SET b.statut = $statut, b.type = $type
     WITH b
     OPTIONAL MATCH (:Utilisateur)-[old:POSSEDE]->(b)
     DELETE old
     WITH b
     MATCH (u:Utilisateur {id: $userId})
     MERGE (u)-[:POSSEDE]->(b)`,
    { id: badge._id, statut: badge.statut, type: badge.type, userId: badge.user_id }
  );
}

async function syncRuleToNeo4j(rule) {
  if (!rule.actif) {
    await graph.executeQuery(
      `MATCH (g:Groupe {id: $role})-[a:A_ACCES_A]->(b:Batiment {id: $buildingId})
       DELETE a`,
      { role: rule.role, buildingId: rule.building_id }
    );
    return;
  }

  const firstPlage = Array.isArray(rule.plages) && rule.plages.length ? rule.plages[0] : {};
  await graph.executeQuery(
    `MERGE (g:Groupe {id: $role})
     ON CREATE SET g.nom = $role
     WITH g
     MATCH (b:Batiment {id: $buildingId})
     MERGE (g)-[a:A_ACCES_A]->(b)
     SET a.debut = $debut, a.fin = $fin, a.jours = $jours, a.niveaux = $niveaux`,
    {
      role: rule.role,
      buildingId: rule.building_id,
      debut: firstPlage.debut || '07:00',
      fin: firstPlage.fin || '21:00',
      jours: Array.isArray(rule.jours) ? rule.jours : [1, 2, 3, 4, 5],
      niveaux: Array.isArray(rule.niveaux_zone) ? rule.niveaux_zone : ['public'],
    }
  );
}

async function syncBuildingToNeo4j(building) {
  await graph.executeQuery(
    `MERGE (b:Batiment {id: $id})
     SET b.nom = $nom, b.niveau = $niveau`,
    {
      id: building._id,
      nom: building.nom,
      niveau: building.niveau_securite || 'public',
    }
  );

  const zones = Array.isArray(building.zones) ? building.zones : [];
  for (const z of zones) {
    await graph.executeQuery(
      `MATCH (b:Batiment {id: $buildingId})
       MERGE (z:Zone {id: $zoneId})
       SET z.nom = $zoneNom, z.niveau = $zoneNiveau
       MERGE (b)-[:CONTIENT]->(z)`,
      {
        buildingId: building._id,
        zoneId: z.zone_id,
        zoneNom: z.nom,
        zoneNiveau: z.niveau || 'public',
      }
    );

    const aps = Array.isArray(z.access_points) ? z.access_points : [];
    for (const ap of aps) {
      await graph.executeQuery(
        `MATCH (z:Zone {id: $zoneId})
         MERGE (pa:PointAcces {id: $apId})
         MERGE (z)-[:A_POINT_ACCES]->(pa)`,
        { zoneId: z.zone_id, apId: ap.id }
      );
    }
  }
}

module.exports = {
  syncUserToNeo4j,
  syncBadgeToNeo4j,
  syncRuleToNeo4j,
  syncBuildingToNeo4j,
};
