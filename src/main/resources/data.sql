INSERT INTO users (username, full_name, email, department, role, password) VALUES ('alice', 'Alice Pratama', 'alice@koneksi.id', 'Desk Infrastruktur', 'KONTRIBUTOR', 'alice123');
INSERT INTO users (username, full_name, email, department, role, password) VALUES ('bob', 'Bob Santoso', 'bob@koneksi.id', 'Lab Jaringan', 'REPORTER', 'bob123');
INSERT INTO users (username, full_name, email, department, role, password) VALUES ('admin', 'Redaksi Sistem', 'admin@koneksi.id', 'Teknologi & Sistem', 'ADMIN', 'admin123');
INSERT INTO users (username, full_name, email, department, role, password) VALUES ('charlie', 'Charlie Wijaya', 'charlie@koneksi.id', 'Riset & Data', 'KONTRIBUTOR', 'charlie123');
INSERT INTO users (username, full_name, email, department, role, password) VALUES ('diana', 'Diana Kusuma', 'diana@koneksi.id', 'Keamanan Siber', 'EDITOR', 'diana123');
INSERT INTO users (username, full_name, email, department, role, password) VALUES ('evan', 'Evan Hartono', 'evan@koneksi.id', 'Kebijakan Digital', 'REPORTER', 'evan123');

INSERT INTO announcements (title, author, body, created_at) VALUES (
    'Undangan Diskusi Terbuka: Arsitektur Jaringan Tangguh di Jakarta',
    'Desk Infrastruktur',
    'Meja redaksi mengundang pembaca dan praktisi jaringan untuk hadir pada sesi diskusi terbuka akhir bulan ini membahas ketahanan peering regional.',
    '2026-12-15 10:00'
);
INSERT INTO announcements (title, author, body, created_at) VALUES (
    'Surat Pembaca: Pentingnya Audit Terbuka pada Infrastruktur Publik',
    'Raka Mahendra · Bandung',
    'Liputan edisi lalu membuka mata kami mengenai pentingnya keterbukaan data latensi layanan publik di tingkat kota dan provinsi.',
    '2026-12-16 14:20'
);
INSERT INTO announcements (title, author, body, created_at) VALUES (
    'Catatan Redaksi: Pembaruan Peta Latensi Gerbang Internet Indonesia Q4',
    'Redaksi Koneksi.id',
    'Arsip riset <em>laporan-latensi-nusantara-2026.txt</em> telah diperbarui dengan tambahan pengukuran rute Jakarta, Surabaya, dan Makassar.',
    '2026-12-17 08:15'
);
