#!/usr/bin/env bash
set -euo pipefail

DOMAIN="${DOMAIN:?Cần DOMAIN, ví dụ phanmemcongvu.com}"
UPLOAD="${1:?Cần thư mục chứa doan.war, database.sql và team-accounts.json}"
JDK_VERSION="25.0.5.1+2"
JDK_FILE="OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz"
JDK_URL="https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/${JDK_FILE}"
TOMCAT_VERSION="11.0.29"
TOMCAT_URL="https://archive.apache.org/dist/tomcat/tomcat-11/v${TOMCAT_VERSION}/bin/apache-tomcat-${TOMCAT_VERSION}.tar.gz"

JAVA_DIR=/opt/java/jdk-${JDK_VERSION}
TOMCAT_HOME=/opt/tomcat/apache-tomcat-${TOMCAT_VERSION}
BASE=/opt/doan/base
DATA=/var/lib/doan/data
CONF=/etc/doan
BACKUPS=/var/backups/doan
DB=doan   # tên CSDL và cũng là tài khoản PostgreSQL của ứng dụng
PORT=18080

log() { printf '\n== %s\n' "$*"; }

free_mb=$(df -Pm / | awk 'NR==2{print $4}')
if [ "${free_mb}" -lt 2048 ]; then
  echo "Ổ đĩa / chỉ còn ${free_mb} MB, cần ít nhất 2048 MB. Xem docs/huong-dan-vps.md, mục Ổ đĩa đầy."
  exit 1
fi

log "Gói hệ thống"
export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y -qq nginx certbot python3-certbot-nginx ufw curl ca-certificates openssl postgresql >/dev/null

log "Tường lửa: chỉ mở SSH, HTTP, HTTPS"
ufw allow OpenSSH >/dev/null
ufw allow 'Nginx Full' >/dev/null
ufw --force enable >/dev/null
ufw status | head -6

log "Temurin JDK ${JDK_VERSION}"
if [ ! -x "${JAVA_DIR}/bin/java" ]; then
  tmp=$(mktemp -d)
  curl -fsSL -o "${tmp}/${JDK_FILE}" "${JDK_URL}"
  curl -fsSL -o "${tmp}/jdk.sha256" "${JDK_URL}.sha256.txt"
  (cd "$tmp" && echo "$(cut -d' ' -f1 jdk.sha256)  ${JDK_FILE}" | sha256sum -c -)
  mkdir -p "${JAVA_DIR}"
  tar -xzf "${tmp}/${JDK_FILE}" -C "${JAVA_DIR}" --strip-components=1
  rm -rf "$tmp"
fi
"${JAVA_DIR}/bin/java" -version 2>&1 | head -2

log "Tomcat ${TOMCAT_VERSION}"
if [ ! -x "${TOMCAT_HOME}/bin/catalina.sh" ]; then
  tmp=$(mktemp -d)
  curl -fsSL -o "${tmp}/tomcat.tar.gz" "${TOMCAT_URL}"
  curl -fsSL -o "${tmp}/tomcat.sha512" "${TOMCAT_URL}.sha512"
  (cd "$tmp" && echo "$(cut -d' ' -f1 tomcat.sha512)  tomcat.tar.gz" | sha512sum -c -)
  mkdir -p "${TOMCAT_HOME}"
  tar -xzf "${tmp}/tomcat.tar.gz" -C "${TOMCAT_HOME}" --strip-components=1
  rm -rf "${TOMCAT_HOME}/webapps" "$tmp"
fi

log "Tài khoản dịch vụ và thư mục"
id doan >/dev/null 2>&1 || useradd --system --home /opt/doan --shell /usr/sbin/nologin doan
chown -R root:doan "${TOMCAT_HOME}" && chmod -R u+rwX,g+rX,g-w,o-rwx "${TOMCAT_HOME}"
mkdir -p "${BASE}"/{conf,logs,temp,webapps,work} "${DATA}" "${CONF}" /opt/doan/releases
cp -r "${TOMCAT_HOME}/conf/." "${BASE}/conf/"
cat > "${BASE}/conf/server.xml" <<XML
<?xml version="1.0" encoding="UTF-8"?>
<Server port="-1" shutdown="SHUTDOWN">
  <Listener className="org.apache.catalina.startup.VersionLoggerListener"/>
  <Listener className="org.apache.catalina.core.JreMemoryLeakPreventionListener"/>
  <Service name="Catalina">
    <!-- Chỉ nghe loopback; Nginx kết thúc TLS và chuyển tiếp vào đây. -->
    <Connector port="${PORT}" address="127.0.0.1" protocol="HTTP/1.1" connectionTimeout="20000"
               maxPostSize="6291456" compression="on" scheme="https" secure="true" proxyName="${DOMAIN}" proxyPort="443"
               server="Doan"/>
    <Engine name="Catalina" defaultHost="localhost">
      <Host name="localhost" appBase="webapps" unpackWARs="true" autoDeploy="false">
        <Valve className="org.apache.catalina.valves.RemoteIpValve" internalProxies="127\.0\.0\.1"
               remoteIpHeader="x-forwarded-for" protocolHeader="x-forwarded-proto"/>
        <Valve className="org.apache.catalina.valves.AccessLogValve" directory="logs" prefix="access" suffix=".log"
               pattern="%a %t &quot;%r&quot; %s %b %D"/>
        <Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false"/>
      </Host>
    </Engine>
  </Service>
</Server>
XML

log "PostgreSQL: tài khoản, CSDL và bảng"
systemctl enable --now postgresql >/dev/null 2>&1
as_postgres() { (cd / && runuser -u postgres -- "$@"); }
chown root:doan "${CONF}" && chmod 750 "${CONF}"
# Mật khẩu sinh một lần rồi dùng lại ở các lần cập nhật sau.
[ -s "${CONF}/db-password" ] || (umask 077 && openssl rand -hex 24 > "${CONF}/db-password")
DB_PASSWORD=$(cat "${CONF}/db-password")
if [ "$(as_postgres psql -XAtc "SELECT 1 FROM pg_roles WHERE rolname = '${DB}'")" != 1 ]; then
  as_postgres createuser --no-superuser --no-createdb --no-createrole "${DB}"
fi
as_postgres psql -Xq -v ON_ERROR_STOP=1 <<SQL
ALTER ROLE ${DB} LOGIN PASSWORD '${DB_PASSWORD}';
SQL
if [ "$(as_postgres psql -XAtc "SELECT 1 FROM pg_database WHERE datname = '${DB}'")" != 1 ]; then
  as_postgres createdb --owner="${DB}" --encoding=UTF8 --locale=C.UTF-8 --template=template0 "${DB}"
fi
# Tạo bảng bằng chính tài khoản và đường kết nối mà ứng dụng sẽ dùng.
PGPASSWORD="${DB_PASSWORD}" PGOPTIONS='-c client_min_messages=warning' \
  psql -Xq -v ON_ERROR_STOP=1 -h 127.0.0.1 -U "${DB}" -d "${DB}" -f "${UPLOAD}/database.sql"
as_postgres psql -XAtc "SELECT 'PostgreSQL ' || current_setting('server_version') || ', nghe tại ' || current_setting('listen_addresses')"

log "Sao lưu hằng ngày vào ${BACKUPS}"
install -d -m 700 "${BACKUPS}"
cat > /usr/local/sbin/doan-backup <<BACKUP
#!/usr/bin/env bash
# Sao lưu CSDL và tệp đính kèm của Doan, giữ 14 ngày.
set -euo pipefail
umask 077
stamp=\$(date +%Y%m%d-%H%M%S)
cd /
runuser -u postgres -- pg_dump -Fc ${DB} > "${BACKUPS}/.db.tmp"
mv "${BACKUPS}/.db.tmp" "${BACKUPS}/doan-\${stamp}.dump"
tar -czf "${BACKUPS}/.files.tmp" -C "${DATA}" . || [ \$? -eq 1 ]   # mã 1: có tệp đang được ghi, vẫn dùng được
mv "${BACKUPS}/.files.tmp" "${BACKUPS}/doan-\${stamp}.files.tar.gz"
find "${BACKUPS}" -maxdepth 1 -name 'doan-*' -mtime +14 -delete
echo "Đã sao lưu: ${BACKUPS}/doan-\${stamp}.dump"
BACKUP
chmod 700 /usr/local/sbin/doan-backup
cat > /etc/systemd/system/doan-backup.service <<UNIT
[Unit]
Description=Sao luu CSDL va tep dinh kem cua Doan
After=postgresql.service

[Service]
Type=oneshot
ExecStart=/usr/local/sbin/doan-backup
UNIT
cat > /etc/systemd/system/doan-backup.timer <<UNIT
[Unit]
Description=Sao luu Doan hang ngay

[Timer]
OnCalendar=*-*-* 02:30:00
Persistent=true

[Install]
WantedBy=timers.target
UNIT

log "Tài khoản nhóm và bản WAR"
install -m 640 -o root -g doan "${UPLOAD}/team-accounts.json" "${CONF}/team-accounts.json"
stamp=$(date +%Y%m%d-%H%M%S)
install -m 644 "${UPLOAD}/doan.war" "/opt/doan/releases/doan-${stamp}.war"
ls -1t /opt/doan/releases/*.war | tail -n +6 | xargs -r rm -f   # giữ 5 bản gần nhất để quay lại

cat > "${CONF}/doan.env" <<ENV
JAVA_HOME=${JAVA_DIR}
CATALINA_HOME=${TOMCAT_HOME}
CATALINA_BASE=${BASE}
CATALINA_PID=${BASE}/temp/tomcat.pid
CATALINA_OPTS=-Xms256m -Xmx1024m -Duser.timezone=Asia/Ho_Chi_Minh -Dfile.encoding=UTF-8
UBND_DEMO_PROFILE=vps
UBND_MAIL_CONFIG=${CONF}/mail.local.properties
UBND_DATA_DIR=${DATA}
UBND_TEAM_ACCOUNTS=${CONF}/team-accounts.json
UBND_STORAGE=postgres
UBND_DB_URL=jdbc:postgresql://127.0.0.1:5432/${DB}
UBND_DB_USER=${DB}
UBND_DB_PASSWORD=${DB_PASSWORD}
ENV
chown root:doan "${CONF}/doan.env" && chmod 640 "${CONF}/doan.env"   # có mật khẩu CSDL

cat > /etc/systemd/system/doan.service <<UNIT
[Unit]
Description=Doan - Van phong thong minh UBND xa (Tomcat)
After=network.target postgresql.service
Wants=postgresql.service

[Service]
Type=forking
User=doan
Group=doan
EnvironmentFile=${CONF}/doan.env
ExecStart=${TOMCAT_HOME}/bin/startup.sh
ExecStop=${TOMCAT_HOME}/bin/shutdown.sh
PIDFile=${BASE}/temp/tomcat.pid
SuccessExitStatus=143
Restart=on-failure
UMask=0027
NoNewPrivileges=true
ProtectSystem=full
PrivateTmp=true

[Install]
WantedBy=multi-user.target
UNIT

systemctl daemon-reload
systemctl stop doan 2>/dev/null || true
/usr/local/sbin/doan-backup   # luôn sao lưu trước khi thay bản mới
if [ "${RESET_DATA:-0}" = "1" ]; then
  as_postgres psql -Xq -v ON_ERROR_STOP=1 -d "${DB}" -c "DELETE FROM app_snapshot"
  log "Sẽ nạp lại dữ liệu mẫu; dữ liệu cũ nằm trong bản sao lưu ở trên"
fi
if [ -f "${DATA}/state.json" ]; then
  log "Lưu ý: ${DATA}/state.json là kho JSON cũ, ứng dụng không còn đọc tệp này"
fi
rm -rf "${BASE}/webapps/ROOT" "${BASE}/work/Catalina"
cp "/opt/doan/releases/doan-${stamp}.war" "${BASE}/webapps/ROOT.war"
chown -R doan:doan /opt/doan "${DATA}"
chmod 750 "${DATA}"
systemctl enable --now doan
systemctl enable --now doan-backup.timer >/dev/null 2>&1
for i in $(seq 1 60); do
  curl -fs "http://127.0.0.1:${PORT}/api/health" >/dev/null 2>&1 && break
  sleep 2
done
curl -fs "http://127.0.0.1:${PORT}/api/health" && echo
grep -m1 "Java Home\|JVM Version" "${BASE}/logs/catalina.out" 2>/dev/null || journalctl -u doan --no-pager | tail -3

log "Chứng chỉ HTTPS cho ${DOMAIN} và www.${DOMAIN}"
if [ ! -f "/etc/letsencrypt/live/${DOMAIN}/fullchain.pem" ]; then
  rm -f /etc/nginx/sites-enabled/default
  systemctl reload nginx
  certbot certonly --nginx --non-interactive --agree-tos --register-unsafely-without-email \
    -d "${DOMAIN}" -d "www.${DOMAIN}"
fi

log "Nginx"
SSL_EXTRA=""
[ -f /etc/letsencrypt/options-ssl-nginx.conf ] && SSL_EXTRA="include /etc/letsencrypt/options-ssl-nginx.conf;"
[ -f /etc/letsencrypt/ssl-dhparams.pem ] && SSL_EXTRA="${SSL_EXTRA} ssl_dhparam /etc/letsencrypt/ssl-dhparams.pem;"
cat > /etc/nginx/sites-available/doan.conf <<NGINX
server {
    listen 80;
    listen [::]:80;
    server_name ${DOMAIN} www.${DOMAIN};
    return 301 https://${DOMAIN}\$request_uri;
}
server {
    listen 443 ssl http2;
    listen [::]:443 ssl http2;
    server_name www.${DOMAIN};
    ssl_certificate /etc/letsencrypt/live/${DOMAIN}/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/${DOMAIN}/privkey.pem;
    return 301 https://${DOMAIN}\$request_uri;
}
server {
    listen 443 ssl http2;
    listen [::]:443 ssl http2;
    server_name ${DOMAIN};
    ssl_certificate /etc/letsencrypt/live/${DOMAIN}/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/${DOMAIN}/privkey.pem;
    ${SSL_EXTRA}
    server_tokens off;
    add_header Strict-Transport-Security "max-age=86400" always;
    client_max_body_size 26m;

    location / {
        proxy_pass http://127.0.0.1:${PORT};
        proxy_set_header Host \$host;
        proxy_set_header X-Forwarded-Proto https;
        proxy_set_header X-Forwarded-For \$remote_addr;
        proxy_read_timeout 60s;
    }
}
NGINX
ln -sf /etc/nginx/sites-available/doan.conf /etc/nginx/sites-enabled/doan.conf
rm -f /etc/nginx/sites-enabled/default
nginx -t
systemctl reload nginx
systemctl enable --now certbot.timer >/dev/null 2>&1 || true

log "Hoàn tất: https://${DOMAIN}"
