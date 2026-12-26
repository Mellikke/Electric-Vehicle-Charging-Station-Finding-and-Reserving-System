# AWS'de yayınlama (EC2)

Projeyi AWS EC2 üzerinde yayınladım. Uygulama tek bir jar olarak çalışıyor: React arayüzü, REST API ve Thymeleaf admin paneli aynı adresten sunuluyor. Veritabanı olarak aynı sunucuya MySQL 8 kurdum.

**Canlı adres:** http://SUNUCU_IP:8080

```
Tarayıcı ──► http://SUNUCU_IP:8080
               ├─ /            React (kullanıcı / işletmeci)
               ├─ /api/**      REST API
               └─ /admin/**    Thymeleaf admin paneli
                    │
                    ▼
               MySQL (aynı sunucu, 3306)
```

Aşağıda izlediğim adımları sırasıyla yazdım.

---

## 1. Jar dosyasını ürettim

Kendi bilgisayarımda proje klasöründe `build.sh` betiğini çalıştırdım:

```bash
./build.sh
```

Bu betik önce React uygulamasını derliyor (`npm run build`), sonra Maven ile Spring Boot projesini paketliyor. `pom.xml` içinde React'in çıktısını (`frontend/dist`) jar'ın içine `static/` olarak koyduğum için tek jar hem API'yi hem React'i hem de Thymeleaf sayfalarını sunuyor.

Çıktı: `backend/target/backend-0.0.1-SNAPSHOT.jar`

## 2. EC2 sunucusunu oluşturdum

AWS hesabımı ücretsiz planda (Free plan, 100 USD kredi) kullandım. AWS konsolunda **Europe (Frankfurt) eu-central-1** bölgesini seçip **EC2 → Bulut sunucusu başlat** ile şu ayarlarla bir sunucu oluşturdum:

| Ayar | Değer |
|---|---|
| Ad | `sarjbul` |
| İşletim sistemi | Ubuntu Server 24.04 LTS |
| Sunucu türü | `t3.micro` (1 GB RAM) |
| Anahtar çifti | `sarjbul-key` (RSA, `.pem`) |
| Disk | 16 GB |
| Güvenlik grubu | SSH (22) ve Özel TCP (8080), kaynak: Her yer |

SSH'ye erişim yalnızca indirdiğim `.pem` anahtarıyla mümkün olduğu için 22 portunu her yere açmak bu proje için yeterli oldu. 8080 portunu, uygulamaya tarayıcıdan erişilebilsin diye açtım.

## 3. Sunucuya bağlandım

```bash
chmod 400 ~/Downloads/sarjbul-key.pem
ssh -i ~/Downloads/sarjbul-key.pem ubuntu@SUNUCU_IP
```

`chmod 400` komutunu, SSH'nin anahtar dosyasını kabul etmesi için (dosyayı sadece benim okuyabilmem için) çalıştırdım.

## 4. Sunucuyu hazırladım

Sunucuda 1 GB RAM olduğu ve Spring Boot ile MySQL birlikte çalışacağı için önce 2 GB swap alanı ekledim:

```bash
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

Ardından Java 21 ve MySQL'i kurdum:

```bash
sudo apt update
sudo apt install -y openjdk-21-jre-headless mysql-server
```

## 5. Veritabanını oluşturdum

Uygulamanın kullanacağı veritabanını ve ona özel bir MySQL kullanıcısını oluşturdum (root kullanıcısını uygulamada kullanmamak için):

```bash
sudo mysql -e "CREATE DATABASE aracsarj_db CHARACTER SET utf8mb4;
CREATE USER 'sarj'@'localhost' IDENTIFIED BY 'VT_SIFRESI';
GRANT ALL PRIVILEGES ON aracsarj_db.* TO 'sarj'@'localhost';
FLUSH PRIVILEGES;"
```

### Yerel verileri sunucuya taşıdım

Yerelde oluşturduğum kullanıcıları, Open Charge Map'ten içe aktardığım istasyonları ve rezervasyonları sunucuya aynen taşıdım. Kendi bilgisayarımda Docker'daki MySQL'den yedek aldım ve sunucuya gönderdim:

```bash
docker exec arac-sarj mysqldump -uroot -p<YEREL_ROOT_SIFRESI> aracsarj_db > ~/dump.sql
scp -i ~/Downloads/sarjbul-key.pem ~/dump.sql ubuntu@SUNUCU_IP:~/
```

Sunucuda yedeği yükledim:

```bash
mysql -u sarj -p aracsarj_db < ~/dump.sql
```

Taşımadan sonra sunucuda 9 kullanıcı ve 288 istasyon olduğunu kontrol ettim.

## 6. Jar dosyasını sunucuya yükledim

```bash
scp -i ~/Downloads/sarjbul-key.pem backend/target/backend-0.0.1-SNAPSHOT.jar ubuntu@SUNUCU_IP:~/app.jar
```

## 7. Uygulamayı servis olarak çalıştırdım

Uygulama terminal kapandığında da çalışmaya devam etsin ve sunucu yeniden başlarsa kendiliğinden açılsın diye bir systemd servisi oluşturdum:

```bash
sudo nano /etc/systemd/system/sarjbul.service
```

```ini
[Unit]
Description=SarjBul
After=network.target mysql.service

[Service]
User=ubuntu
WorkingDirectory=/home/ubuntu
Environment=TZ=Europe/Istanbul
Environment=SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/aracsarj_db
Environment=SPRING_DATASOURCE_USERNAME=sarj
Environment=SPRING_DATASOURCE_PASSWORD=VT_SIFRESI
Environment=SPRING_JPA_SHOW_SQL=false
ExecStart=/usr/bin/java -Xmx512m -Duser.timezone=Europe/Istanbul -jar /home/ubuntu/app.jar
Restart=always

[Install]
WantedBy=multi-user.target
```

Veritabanı bağlantı bilgilerini ortam değişkenleriyle verdim. Spring Boot bu değişkenleri `application.properties` içindeki yerel ayarların yerine kullanıyor, böylece aynı jar hem yerelde hem sunucuda çalışıyor. Rezervasyon saatleri doğru hesaplansın diye saat dilimini `Europe/Istanbul` olarak ayarladım.

Servisi başlattım:

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now sarjbul
sudo journalctl -u sarjbul -f
```

Loglarda `Started BackendApplication` satırını gördükten sonra uygulamanın çalıştığından emin oldum. Admin hesabı veri taşıma sırasında geldiği için `AdminInitializer` yeni bir admin oluşturmadı.

## 8. Test ettim

- http://SUNUCU_IP:8080 → giriş seçim ekranı, kayıt ve giriş, istasyon arama, rezervasyon
- http://SUNUCU_IP:8080/admin → Thymeleaf admin paneli
- İşletmeci girişi ve gelen talepler sayfası
- Admin panelinden Open Charge Map'ten istasyon çekme (harici API'nin sunucuda da çalıştığını kontrol etmek için)
- Farklı bir cihazdan (telefon, mobil veri) erişim

## Güncelleme

Kodda değişiklik yaptığımda şu üç adımı uyguluyorum:

```bash
./build.sh
scp -i ~/Downloads/sarjbul-key.pem backend/target/backend-0.0.1-SNAPSHOT.jar ubuntu@SUNUCU_IP:~/app.jar
ssh -i ~/Downloads/sarjbul-key.pem ubuntu@SUNUCU_IP "sudo systemctl restart sarjbul"
```

## Notlar

| Durum | Açıklama |
|---|---|
| Sayfa açılmazsa | Güvenlik grubunda 8080 portunun açık olduğunu kontrol ederim. |
| `Access denied for user 'sarj'` | Servis dosyasındaki veritabanı şifresi 5. adımdakiyle aynı olmalı. |
| `OutOfMemoryError` | Swap alanının açık olduğunu kontrol ederim (4. adım). |
| IP adresi | EC2 sunucusu durdurulup yeniden başlatılırsa genel IP adresi değişir; bu yüzden sunucuyu durdurmuyorum. |
| Loglar | `sudo journalctl -u sarjbul -n 50 --no-pager` |