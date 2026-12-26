const express = require('express');
const { db, cass, graph } = require('./config/databases');
const authRoutes = require('./routes/authRoutes');
const alertsRoutes = require('./routes/alertsRoutes');
const historyRoutes = require('./routes/historyRoutes');
const buildingsRoutes = require('./routes/buildingsRoutes');
const profileRoutes = require('./routes/profileRoutes');
const accessRequestsRoutes = require('./routes/accessRequestsRoutes');
const simulatorRoutes = require('./routes/simulatorRoutes');
const adminRoutes = require('./routes/adminRoutes');
const statsRoutes = require('./routes/statsRoutes');

const app = express();
app.use(express.json());

// Routes API
app.use('/api', authRoutes);
app.use('/api', alertsRoutes);
app.use('/api', historyRoutes);
app.use('/api', buildingsRoutes);
app.use('/api', profileRoutes);
app.use('/api', accessRequestsRoutes);
app.use('/api', simulatorRoutes);
app.use('/api', adminRoutes);
app.use('/api', statsRoutes);

// Vérifier les 3 connexions
app.get('/api/health', async (req, res) => {
  const test = p => p.then(() => 'OK', e => 'ERREUR : ' + e.message);
  res.json({
    mongodb: await test(db.command({ ping: 1 })),
    cassandra: await test(cass.execute('SELECT now() FROM system.local')),
    neo4j: await test(graph.verifyConnectivity()),
  });
});

app.use((err, req, res, next) => {
  console.error(err.message);
  res.status(err.status || 500).json({ erreur: 'Erreur serveur' });
});

const HOST = process.env.HOST || '0.0.0.0';
const PORT = Number(process.env.PORT || 3000);
app.listen(PORT, HOST, err => {
  if (err) {
    console.error('Démarrage impossible (port 3000 déjà utilisé ?) : ' + err.message);
    process.exit(1);
  }
  console.log(`API prête sur http://localhost:${PORT} (écoute ${HOST}, test : /api/health)`);
});
