#!/usr/bin/env python3
"""Minimal PRIVATE SQLite FTS5 + source-locator database example. Not app production DB."""
import argparse,sqlite3
SCHEMA="""
PRAGMA foreign_keys=ON;
CREATE TABLE IF NOT EXISTS source (id TEXT PRIMARY KEY, work TEXT NOT NULL, sha256 TEXT NOT NULL, rights TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS passage (id TEXT PRIMARY KEY, source_id TEXT NOT NULL REFERENCES source(id), physical_page INTEGER NOT NULL, reviewed INTEGER NOT NULL DEFAULT 0, content TEXT NOT NULL);
CREATE VIRTUAL TABLE IF NOT EXISTS passage_fts USING fts5(content, content='passage', content_rowid='rowid');
CREATE TRIGGER IF NOT EXISTS passage_ai AFTER INSERT ON passage BEGIN INSERT INTO passage_fts(rowid,content) VALUES(new.rowid,new.content);END;
CREATE TRIGGER IF NOT EXISTS passage_ad AFTER DELETE ON passage BEGIN INSERT INTO passage_fts(passage_fts,rowid,content) VALUES('delete',old.rowid,old.content);END;
CREATE TRIGGER IF NOT EXISTS passage_au AFTER UPDATE ON passage BEGIN INSERT INTO passage_fts(passage_fts,rowid,content) VALUES('delete',old.rowid,old.content);INSERT INTO passage_fts(rowid,content) VALUES(new.rowid,new.content);END;
"""
def main():
 p=argparse.ArgumentParser();p.add_argument('--db',required=True);a=p.parse_args();db=sqlite3.connect(a.db);db.executescript(SCHEMA);print('Created empty private FTS5 schema; insert only authorized, reviewed local passages; no book text bundled.');db.close()
if __name__=='__main__':main()
