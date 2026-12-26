const crypto = require('crypto');
const express = require('express');
const { db } = require('../config/databases');
const { auth, role, audit, getClientIp } = require('../middleware/auth');

const router = express.Router();

// Liste des demandes d'accès exceptionnel de l'utilisateur connecté
router.get('/access-requests/my', auth, async (req, res, next) => {
  try {
    const requests = await db.collection('access_requests')
      .find({ user_id: req.user.id })
      .sort({ created_at: -1 })
      .limit(50)
      .toArray();

    const buildingIds = Array.from(new Set(requests.map(r => r.building_id).filter(Boolean)));
    const buildings = buildingIds.length
      ? await db.collection('buildings').find({ _id: { $in: buildingIds } }, { projection: { nom: 1 } }).toArray()
      : [];
    const bMap = new Map(buildings.map(b => [b._id, b.nom]));

    res.json(requests.map(r => ({
      ...r,
      building_nom: bMap.get(r.building_id) || null,
    })));
  } catch (err) {
    next(err);
  }
});

// Créer une demande d'accès exceptionnel
router.post('/access-requests', auth, async (req, res, next) => {
  try {
    const { building_id, date_debut, date_fin, motif } = req.body || {};
    if (
      typeof building_id !== 'string' || !building_id.trim() ||
      typeof date_debut !== 'string' || !date_debut.trim() ||
      typeof date_fin !== 'string' || !date_fin.trim() ||
      typeof motif !== 'string' || !motif.trim()
    ) {
      return res.status(400).json({ erreur: 'building_id, date_debut, date_fin et motif sont obligatoires' });
    }

    const building = await db.collection('buildings').findOne({ _id: building_id.trim() });
    if (!building) {
      return res.status(404).json({ erreur: 'Bâtiment introuvable' });
    }

    const doc = {
      _id: `REQ-${Date.now()}-${crypto.randomBytes(2).toString('hex')}`,
      user_id: req.user.id,
      building_id: building._id,
      date_debut: date_debut.trim(),
      date_fin: date_fin.trim(),
      motif: motif.trim(),
      statut: 'en_attente',
      created_at: new Date(),
      reviewed_by: null,
      reviewed_at: null,
    };

    await db.collection('access_requests').insertOne(doc);
    await audit(req.user.id, 'CREATE_ACCESS_REQUEST', 'access_requests', doc._id, getClientIp(req));

    res.status(201).json({ ...doc, building_nom: building.nom });
  } catch (err) {
    next(err);
  }
});

// Liste de toutes les demandes (admin / responsable_departement)
router.get('/access-requests', auth, role('admin', 'responsable_departement'), async (req, res, next) => {
  try {
    const filtre = typeof req.query.statut === 'string' && req.query.statut.trim()
      ? { statut: req.query.statut.trim() }
      : {};
    const requests = await db.collection('access_requests').find(filtre).sort({ created_at: -1 }).limit(100).toArray();
    const userIds = Array.from(new Set(requests.map(r => r.user_id).filter(Boolean)));
    const buildingIds = Array.from(new Set(requests.map(r => r.building_id).filter(Boolean)));
    const [users, buildings] = await Promise.all([
      userIds.length ? db.collection('users').find({ _id: { $in: userIds } }, { projection: { prenom: 1, nom: 1 } }).toArray() : [],
      buildingIds.length ? db.collection('buildings').find({ _id: { $in: buildingIds } }, { projection: { nom: 1 } }).toArray() : [],
    ]);
    const uMap = new Map(users.map(u => [u._id, `${u.prenom} ${u.nom}`]));
    const bMap = new Map(buildings.map(b => [b._id, b.nom]));

    res.json(requests.map(r => ({
      ...r,
      user_nom: uMap.get(r.user_id) || r.user_id,
      building_nom: bMap.get(r.building_id) || null,
    })));
  } catch (err) {
    next(err);
  }
});

// Approuver ou refuser une demande d'accès exceptionnel
router.patch('/access-requests/:id', auth, role('admin', 'responsable_departement'), async (req, res, next) => {
  try {
    const statut = req.body && req.body.statut;
    if (!['approuvee', 'refusee'].includes(statut)) {
      return res.status(400).json({ erreur: 'statut : approuvee ou refusee' });
    }
    const r = await db.collection('access_requests').updateOne(
      { _id: req.params.id },
      { $set: { statut, reviewed_by: req.user.id, reviewed_at: new Date() } }
    );
    if (!r.matchedCount) {
      return res.status(404).json({ erreur: 'Demande introuvable' });
    }
    await audit(req.user.id, 'REVIEW_ACCESS_REQUEST', 'access_requests', req.params.id, getClientIp(req));
    res.json({ ok: true, statut });
  } catch (err) {
    next(err);
  }
});

module.exports = router;
