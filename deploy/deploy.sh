#!/bin/bash
# ============================================================
# 智汇空间 · 华为云 ECS 一键部署脚本 (Ubuntu 22.04)
# 用法: cd zhihui-space && bash deploy/deploy.sh
# 作用: 装 JDK17/MySQL/Nginx/Node → 初始化数据库 → 构建前后端 → 部署并启动
# ============================================================
set -e

APP_DIR=$(cd "$(dirname "$0")/.." && pwd)
DB_PWD_FILE=/root/.zhihui_db_pwd
WWW_DIR=/var/www/zhihui

echo "==== 智汇空间部署开始，项目目录: $APP_DIR ===="

echo "[1/9] 安装基础软件 (JDK17 / MySQL / Nginx / Maven / Git) ..."
export DEBIAN_FRONTEND=noninteractive
apt update -y
apt install -y openjdk-17-jdk mysql-server nginx maven git curl

echo "[2/9] 配置 Maven 阿里云镜像 ..."
mkdir -p /root/.m2
cat > /root/.m2/settings.xml <<'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0">
  <mirrors>
    <mirror>
      <id>aliyun</id>
      <mirrorOf>central</mirrorOf>
      <url>https://maven.aliyun.com/repository/public</url>
    </mirror>
  </mirrors>
</settings>
EOF

echo "[3/9] 安装 Node.js 20 (华为云镜像) ..."
if ! command -v node >/dev/null 2>&1 || [ "$(node -v)" != "v20.18.0" ]; then
  curl -fsSL -o /tmp/node.tar.gz https://repo.huaweicloud.com/nodejs/v20.18.0/node-v20.18.0-linux-x64.tar.gz
  tar -xzf /tmp/node.tar.gz -C /usr/local --strip-components=1
fi
echo "Node: $(node -v)"

echo "[4/9] 初始化数据库 ..."
if [ ! -f "$DB_PWD_FILE" ]; then
  DB_PWD="Zhihui$(date +%s | tail -c 6)"
  echo "$DB_PWD" > "$DB_PWD_FILE"
  chmod 600 "$DB_PWD_FILE"
  mysql -e "ALTER USER 'root'@'localhost' IDENTIFIED WITH mysql_native_password BY '$DB_PWD'; FLUSH PRIVILEGES;"
  mysql -uroot -p"$DB_PWD" --default-character-set=utf8mb4 < "$APP_DIR/sql/init.sql"
  mysql -uroot -p"$DB_PWD" --default-character-set=utf8mb4 zhihui_space < "$APP_DIR/sql/upgrade_level.sql"
  mysql -uroot -p"$DB_PWD" --default-character-set=utf8mb4 zhihui_space < "$APP_DIR/sql/upgrade_platform.sql"
  mysql -uroot -p"$DB_PWD" --default-character-set=utf8mb4 zhihui_space < "$APP_DIR/sql/upgrade_extra.sql"
  mysql -uroot -p"$DB_PWD" --default-character-set=utf8mb4 --force zhihui_space < "$APP_DIR/sql/upgrade_cancel.sql" || true
  echo "数据库初始化完成，MySQL root 密码保存在 $DB_PWD_FILE"
else
  echo "数据库已初始化过，执行增量脚本（已存在的列会被自动忽略）..."
  mysql -uroot -p"$DB_PWD" --default-character-set=utf8mb4 --force zhihui_space < "$APP_DIR/sql/upgrade_cancel.sql" || true
  echo "增量脚本执行完毕"
fi
DB_PWD=$(cat "$DB_PWD_FILE")

echo "[5/9] 构建后端 (Maven，首次约 3-5 分钟) ..."
cd "$APP_DIR/backend"
mvn -B -q -DskipTests clean package
JAR=$(ls target/*.jar | grep -v sources | head -1)
echo "后端 jar: $JAR"

echo "[6/9] 构建前端 (Vite) ..."
cd "$APP_DIR/frontend"
npm config set registry https://registry.npmmirror.com
npm install --no-audit --no-fund
npm run build

echo "[7/9] 部署前端静态文件到 $WWW_DIR ..."
rm -rf "$WWW_DIR"
mkdir -p "$WWW_DIR"
cp -r dist/* "$WWW_DIR/"

echo "[8/9] 配置 Nginx 反向代理 ..."
cat > /etc/nginx/sites-available/zhihui <<'EOF'
server {
    listen 80 default_server;
    listen [::]:80 default_server;
    server_name _;
    root /var/www/zhihui;
    index index.html;

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }

    location / {
        try_files $uri $uri/ /index.html;
    }
}
EOF
rm -f /etc/nginx/sites-enabled/default
ln -sf /etc/nginx/sites-available/zhihui /etc/nginx/sites-enabled/zhihui
nginx -t
systemctl restart nginx
systemctl enable nginx

echo "[9/9] 注册后端 systemd 服务 (开机自启) ..."
cat > /etc/systemd/system/zhihui.service <<EOF
[Unit]
Description=Zhihui Space Backend (Spring Boot)
After=network.target mysql.service

[Service]
WorkingDirectory=$APP_DIR/backend
ExecStart=/usr/bin/java -jar $APP_DIR/backend/$JAR --spring.datasource.password=$DB_PWD
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload
systemctl restart zhihui
systemctl enable zhihui

echo "等待后端启动 (15 秒) ..."
sleep 15
echo "本机自检 /api/venues 返回:"
curl -s http://127.0.0.1:8080/api/venues | head -c 200
echo ""
echo "==== 部署完成！浏览器访问 http://110.41.62.195 即可打开智汇空间 ===="
echo "管理员账号: testuser / 123456"