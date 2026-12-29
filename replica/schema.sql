PRAGMA foreign_keys = ON;
CREATE TABLE recipes (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  crop_ratio TEXT NOT NULL DEFAULT '1:1' CHECK (crop_ratio IN ('1:1','4:5','asli')),
  brightness INTEGER NOT NULL DEFAULT 0 CHECK (brightness BETWEEN -100 AND 100),
  contrast INTEGER NOT NULL DEFAULT 0 CHECK (contrast BETWEEN -100 AND 100),
  price_position TEXT NOT NULL DEFAULT 'bawah-kiri'
    CHECK (price_position IN ('bawah-kiri','bawah-kanan','atas-kiri','atas-kanan','tanpa')),
  max_side_px INTEGER NOT NULL DEFAULT 1080 CHECK (max_side_px BETWEEN 320 AND 4096),
  jpeg_quality INTEGER NOT NULL DEFAULT 85 CHECK (jpeg_quality BETWEEN 40 AND 100),
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);
CREATE TABLE jobs (
  id TEXT PRIMARY KEY,
  recipe_id TEXT REFERENCES recipes(id) ON DELETE SET NULL,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);
CREATE TABLE job_photos (
  id TEXT PRIMARY KEY,
  job_id TEXT NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
  source_uri TEXT NOT NULL,
  output_uri TEXT,
  price_idr INTEGER CHECK (price_idr >= 0),
  crop_x REAL NOT NULL DEFAULT 0.5 CHECK (crop_x BETWEEN 0 AND 1),
  crop_y REAL NOT NULL DEFAULT 0.5 CHECK (crop_y BETWEEN 0 AND 1),
  status TEXT NOT NULL DEFAULT 'antre' CHECK (status IN ('antre','proses','selesai','gagal')),
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);
CREATE INDEX idx_jobs_recipe ON jobs(recipe_id);
CREATE INDEX idx_jobs_created ON jobs(created_at);
CREATE INDEX idx_photos_job ON job_photos(job_id, status);
