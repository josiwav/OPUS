.bail on
.timeout 8000
PRAGMA foreign_keys=ON;
BEGIN IMMEDIATE;
INSERT INTO artist(id,name,channelId,lastUpdateTime,bookmarkedAt) VALUES
 ('UCoHRmfxqEHTHoNTddLS3ErQ','Alvaro Diaz','UCoHRmfxqEHTHoNTddLS3ErQ',1760000000000,1760000000000),
 ('UCeN6GRz4bN054slorYxms0w','Tainy','UCeN6GRz4bN054slorYxms0w',1760000000000,NULL),
 ('UCdZtwhUvPz7akSSIbsG1VJA','LATIN MAFIA','UCdZtwhUvPz7akSSIbsG1VJA',1760000000000,NULL),
 ('LAqaAccent','Álvaro Díaz',NULL,1760000000000,NULL),
 ('LAqaSeparator','y',NULL,1760000000000,NULL),
 ('LAqaManual','Mi artista y amigos',NULL,1760000000000,NULL);
INSERT INTO album(id,title,year,songCount,duration,lastUpdateTime,bookmarkedAt,inLibrary)
 VALUES('MPREb_MGCxsmXaPds','OMAKASE',2026,2,417,1760000000000,1760000000000,1760000000000);
INSERT INTO album_artist_map VALUES('MPREb_MGCxsmXaPds','UCoHRmfxqEHTHoNTddLS3ErQ',0);
INSERT INTO song(id,title,duration,albumId,albumName,liked,likedDate,totalPlayTime,inLibrary) VALUES
 ('5GAjsDoTkZs','PERDISTE EL EMMY.',240,'MPREb_MGCxsmXaPds','OMAKASE',1,1760000000000,17000,1760000000000),
 ('euurUq0YNbk','MALASNOTICIAS.',177,'MPREb_MGCxsmXaPds','OMAKASE',1,1760000000001,12000,1760000000001),
 ('OPUS13qa000','Edición manual QA',30,NULL,NULL,0,NULL,0,1760000000002);
INSERT INTO song_album_map VALUES ('5GAjsDoTkZs','MPREb_MGCxsmXaPds',0),('euurUq0YNbk','MPREb_MGCxsmXaPds',1);
INSERT INTO song_artist_map VALUES
 ('5GAjsDoTkZs','UCeN6GRz4bN054slorYxms0w',0),
 ('5GAjsDoTkZs','UCoHRmfxqEHTHoNTddLS3ErQ',1),
 ('5GAjsDoTkZs','LAqaAccent',2),
 ('5GAjsDoTkZs','LAqaSeparator',3),
 ('euurUq0YNbk','UCdZtwhUvPz7akSSIbsG1VJA',0),
 ('euurUq0YNbk','UCoHRmfxqEHTHoNTddLS3ErQ',1),
 ('euurUq0YNbk','LAqaAccent',2),
 ('OPUS13qa000','LAqaManual',0);
INSERT INTO song_edit(songId,artists) VALUES('OPUS13qa000','[{"id":"LAqaManual","name":"Mi artista y amigos"}]');
INSERT INTO playlist(id,name,createdAt,lastUpdateTime,bookmarkedAt)
 VALUES('PLqa131','OPUS 1.3.1 QA',1760000000000,1760000000000,1760000000000);
INSERT INTO playlist_song_map(playlistId,songId,position) VALUES
 ('PLqa131','euurUq0YNbk',0),('PLqa131','5GAjsDoTkZs',1),('PLqa131','OPUS13qa000',2);
INSERT INTO event(songId,timestamp,playTime) VALUES ('5GAjsDoTkZs',1760000017000,17000),('euurUq0YNbk',1760000012000,12000);
COMMIT;
PRAGMA integrity_check;
