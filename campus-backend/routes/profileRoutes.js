const express = require('express');
const { db, graph } = require('../config/databases');
const { auth, audit, getClientIp } = require('../middleware/auth');

const router = express.Router();

// Profil de l'utilisateur connecté + ses badges
router.get('/profile', auth, async (req, res, next) => {
  try {
    const user = await db.collection('users').findOne(
      { _id: req.user.id },
      { projection: { mot_de_passe: 0 } }
    );
    if (!user) {
      return res.status(404).json({ erreur: 'Utilisateur introuvable' });
    }
    const badges = await db.collection('badges')
      .find({ user_id: req.user.id })
      .sort({ date_emission: -1 })
      .toArray();
    res.json({ user, badges });
  } catch (err) {
    next(err);
  }
});

// Badges de l'utilisateur connecté
router.get('/badges/my', auth, async (req, res, next) => {
  try {
    const badges = await db.collection('badges')
      .find({ user_id: req.user.id })
      .sort({ date_emission: -1 })
      .toArray();
    res.json(badges);
  } catch (err) {
    next(err);
  }
});

// Déclarer un badge perdu (MongoDB + Neo4j + audit)
router.post('/badges/:id/lost', auth, async (req, res, next) => {
  try {
    const badge = await db.collection('badges').findOne({ _id: req.params.id });
    if (!badge) {
      return res.status(404).json({ erreur: 'Badge introuvable' });
    }
    if (badge.user_id !== req.user.id && req.user.role !== 'admin') {
      return res.status(403).json({ erreur: 'Vous ne pouvez déclarer perdu que votre propre badge' });
    }
    if (badge.statut === 'perdu') {
      return res.status(400).json({ erreur: 'Ce badge est déjà déclaré perdu' });
    }
    if (badge.statut === 'revoque') {
      return res.status(400).json({ erreur: 'Un badge révoqué ne peut pas être déclaré perdu' });
    }

    await db.collection('badges').updateOne(
      { _id: badge._id },
      { $set: { statut: 'perdu' } }
    );

    await graph.executeQuery(
      'MATCH (b:Badge {id: $id}) SET b.statut = $statut',
      { id: badge._id, statut: 'perdu' }
    );

    await audit(req.user.id, 'REPORT_LOST_BADGE', 'badges', badge._id, getClientIp(req));
    res.json({ ok: true, badge_id: badge._id, statut: 'perdu' });
  } catch (err) {
    next(err);
  }
});

module.exports = router;
