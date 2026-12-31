
# UAP ALPRO - Sistem Manajemen Hotel

## Cara Menjalankan Program

### 1. Prasyarat
Pastikan Java Development Kit (JDK) telah terpasang pada komputer.

### 2. Persiapan Project
Clone repository dengan perintah:

```bash
git clone https://github.com/cintasecc/UAP_ALPRO_MANAJEMEN_HOTEL.git
cd UAP_ALPRO_MANAJEMEN_HOTEL
```

Atau ekstrak file source code, kemudian buka terminal pada folder utama project yang berisi folder `src` dan `data`.

### 3. Kompilasi Program

**macOS/Linux:**

```bash
javac -d out $(find src -name "*.java")
```

**Windows (PowerShell):**

```powershell
javac -d out (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
```

### 4. Jalankan Program

```bash
java -cp out ui.Main
```

### 5. Akun Demo

Login menggunakan salah satu akun berikut:

| Role | Email | Password |
|---|---|---|
| Admin | admin@hotel.local | Admin123! |
| Receptionist | resepsionis1@hotel.local | Resep123! |
| Customer | budi.santoso@mail.com | Customer123! |
