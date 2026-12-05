"""Base SQLite locale : metadonnees, passages et index plein texte FTS5."""
import json
import sqlite3
from contextlib import contextmanager
from datetime import datetime, timezone

SCHEMA = """
CREATE TABLE IF NOT EXISTS documents (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  type TEXT NOT NULL DEFAULT 'ARTICLE',
  titre TEXT NOT NULL DEFAULT '',
  auteurs TEXT NOT NULL DEFAULT '[]',
  annee INTEGER,
  langue TEXT,
  doi TEXT,
  venue TEXT,
  classement TEXT,
  visibilite TEXT NOT NULL DEFAULT 'PRIVE',
  embargo_fin TEXT,
  visibilite_apres TEXT,
  statut TEXT NOT NULL DEFAULT 'TELEVERSE',
  fiche_type TEXT,
  fiche_id INTEGER,
  resume_fr TEXT,
  resume_en TEXT,
  resume_auto TEXT,
  mots_cles TEXT NOT NULL DEFAULT '[]',
  mots_cles_auto TEXT NOT NULL DEFAULT '[]',
  axes TEXT NOT NULL DEFAULT '[]',
  sommaire TEXT NOT NULL DEFAULT '[]',
  confiance TEXT NOT NULL DEFAULT '{}',
  ecarts TEXT NOT NULL DEFAULT '{}',
  champs_manuels TEXT NOT NULL DEFAULT '[]',
  attestation INTEGER NOT NULL DEFAULT 0,
  attestation_le TEXT,
  nb_pages INTEGER,
  ocr INTEGER NOT NULL DEFAULT 0,
  version_pipeline TEXT,
  tentatives INTEGER NOT NULL DEFAULT 0,
  etape TEXT,
  extraction_json TEXT,
  message TEXT,
  consultations INTEGER NOT NULL DEFAULT 0,
  cree_par TEXT,
  cree_le TEXT NOT NULL,
  publie_le TEXT
);
CREATE TABLE IF NOT EXISTS fichiers (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  document_id INTEGER NOT NULL REFERENCES documents(id),
  version INTEGER NOT NULL,
  chemin TEXT NOT NULL,
  nom_origine TEXT,
  sha256 TEXT NOT NULL,
  taille INTEGER NOT NULL,
  courant INTEGER NOT NULL DEFAULT 1,
  antivirus TEXT NOT NULL,
  televerse_le TEXT NOT NULL,
  televerse_par TEXT
);
CREATE TABLE IF NOT EXISTS passages (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  document_id INTEGER NOT NULL REFERENCES documents(id),
  ordre INTEGER NOT NULL,
  section TEXT,
  page_debut INTEGER NOT NULL,
  page_fin INTEGER NOT NULL,
  texte TEXT NOT NULL,
  biblio INTEGER NOT NULL DEFAULT 0,
  vecteur BLOB
);
CREATE INDEX IF NOT EXISTS ix_passages_doc ON passages(document_id);
-- Une ligne par document PUBLIE (rowid = documents.id). Le contenu indexe est deja racinise.
CREATE VIRTUAL TABLE IF NOT EXISTS doc_fts USING fts5(
  titre, mots_cles, resume, auteurs, texte, biblio, tokenize = 'unicode61 remove_diacritics 2');
CREATE TABLE IF NOT EXISTS lexique (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  terme TEXT NOT NULL UNIQUE,
  variantes TEXT NOT NULL DEFAULT '[]',
  axe TEXT
);
CREATE TABLE IF NOT EXISTS journal (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  date TEXT NOT NULL,
  document_id INTEGER,
  action TEXT NOT NULL,
  statut TEXT,
  duree_ms INTEGER,
  utilisateur TEXT,
  message TEXT
);
-- Aucune identite ni adresse IP (cahier 27.4)
CREATE TABLE IF NOT EXISTS requetes (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  date TEXT NOT NULL,
  texte TEXT NOT NULL,
  mode TEXT NOT NULL,
  nb_resultats INTEGER NOT NULL,
  duree_ms INTEGER NOT NULL,
  clic INTEGER
);
CREATE TABLE IF NOT EXISTS parametres_moteur (
  cle TEXT PRIMARY KEY,
  valeur TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS alertes (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  utilisateur TEXT NOT NULL,
  role TEXT NOT NULL DEFAULT 'UTILISATEUR',
  requete TEXT NOT NULL,
  mode TEXT,
  frequence TEXT NOT NULL DEFAULT 'HEBDO',
  derniere_execution TEXT,
  cree_le TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS annexes (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  document_id INTEGER NOT NULL REFERENCES documents(id),
  nom_origine TEXT NOT NULL,
  chemin TEXT NOT NULL,
  taille INTEGER NOT NULL,
  cree_le TEXT NOT NULL,
  cree_par TEXT
);
"""

JSON_FIELDS = ("auteurs", "mots_cles", "mots_cles_auto", "axes", "sommaire", "confiance", "ecarts", "champs_manuels")


def now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


class Database:
    def __init__(self, path):
        self.path = str(path)
        with self.connect() as con:
            con.execute("PRAGMA journal_mode=WAL")
            con.executescript(SCHEMA)
            cols = {r[1] for r in con.execute("PRAGMA table_info(documents)")}
            for col in ("etape", "extraction_json"):
                if col not in cols:
                    con.execute(f"ALTER TABLE documents ADD COLUMN {col} TEXT")
            alert_cols = {r[1] for r in con.execute("PRAGMA table_info(alertes)")}
            if "derniere_execution" not in alert_cols:
                con.execute("ALTER TABLE alertes ADD COLUMN derniere_execution TEXT")
            if "role" not in alert_cols:
                con.execute("ALTER TABLE alertes ADD COLUMN role TEXT NOT NULL DEFAULT 'UTILISATEUR'")

    @contextmanager
    def connect(self):
        """Connexion transactionnelle : commit si tout va bien, rollback sinon."""
        con = sqlite3.connect(self.path, timeout=30)
        con.row_factory = sqlite3.Row
        con.execute("PRAGMA foreign_keys=ON")
        try:
            yield con
            con.commit()
        except Exception:
            con.rollback()
            raise
        finally:
            con.close()


def decode(row) -> dict:
    doc = dict(row)
    for field in JSON_FIELDS:
        if field in doc and isinstance(doc[field], str):
            doc[field] = json.loads(doc[field])
    return doc


def update(con, doc_id: int, **values):
    if not values:
        return
    for key in values:
        if key in JSON_FIELDS:
            values[key] = json.dumps(values[key], ensure_ascii=False)
    cols = ", ".join(f"{k} = ?" for k in values)   # noms de colonnes fournis par le code uniquement
    con.execute(f"UPDATE documents SET {cols} WHERE id = ?", (*values.values(), doc_id))


def log(con, action, document_id=None, statut="OK", duree_ms=None, utilisateur=None, message=None):
    con.execute("INSERT INTO journal(date, document_id, action, statut, duree_ms, utilisateur, message)"
                " VALUES (?,?,?,?,?,?,?)", (now(), document_id, action, statut, duree_ms, utilisateur, message))
