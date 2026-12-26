const express = require('express');
const neo4j = require('neo4j-driver');
const { db, graph } = require('../config/databases');
const { auth } = require('../middleware/auth');

const router = express.Router();

function toJsValue(val) {
  if (neo4j.isInt(val)) return val.toNumber();
  if (Array.isArray(val)) return val.map(toJsValue);
  return val;
}

// Neo4j : bâtiments autorisés pour l'utilisateur connecté
router.get('/my-buildings', auth, async (req, res, next) => {
  try {
    const r = await graph.executeQuery(
      `MATCH (:Utilisateur {id: $id})-[:MEMBRE_DE]->(:Groupe)-[a:A_ACCES_A]->(b:Batiment)
       RETURN b.id AS id, b.nom AS nom, b.niveau AS niveau,
              a.debut AS debut, a.fin AS fin, a.jours AS jours, a.niveaux AS niveaux
       ORDER BY b.id`,
      { id: req.user.id }
    );
    const items = r.records.map(rec => {
      const obj = rec.toObject();
      return {
        id: obj.id,
        nom: obj.nom,
        niveau: obj.niveau || 'public',
        debut: obj.debut || '07:00',
        fin: obj.fin || '21:00',
        jours: toJsValue(obj.jours) || [],
        niveaux: toJsValue(obj.niveaux) || [],
      };
    });
    res.json(items);
  } catch (err) {
    next(err);
  }
});

// MongoDB : liste des bâtiments (pour sélecteurs : demande d'accès, recherche, simulateur)
router.get('/buildings', auth, async (req, res, next) => {
  try {
    const buildings = await db.collection('buildings')
      .find({}, { projection: { _id: 1, nom: 1, niveau_securite: 1, horaires: 1, capacite: 1, ville: 1 } })
      .sort({ _id: 1 })
      .toArray();
    res.json(buildings);
  } catch (err) {
    next(err);
  }
});

module.exports = router;
