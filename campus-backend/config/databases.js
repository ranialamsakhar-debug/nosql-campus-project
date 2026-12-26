const crypto = require('crypto');
const { MongoClient } = require('mongodb');
const cassandra = require('cassandra-driver');
const neo4j = require('neo4j-driver');

// Connexions aux 3 bases NoSQL (campus_acces)
const mongo = new MongoClient(process.env.MONGO_URL || 'mongodb://127.0.0.1:27017', {
  serverSelectionTimeoutMS: 3000,
});
const db = mongo.db('campus_acces');

const cass = new cassandra.Client({
  contactPoints: [process.env.CASSANDRA_HOST || '127.0.0.1'],
  localDataCenter: process.env.CASSANDRA_DC || 'datacenter1',
  keyspace: 'campus_acces',
});

const graph = neo4j.driver(
  process.env.NEO4J_URL || 'bolt://127.0.0.1:7687',
  neo4j.auth.basic(process.env.NEO4J_USER || 'neo4j', process.env.NEO4J_PASSWORD || 'Campus2026!')
);

// Clé JWT générée au démarrage si JWT_SECRET n'est pas défini
const SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');

module.exports = {
  mongo,
  db,
  cass,
  graph,
  SECRET,
};
