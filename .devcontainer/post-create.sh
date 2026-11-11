#!/usr/bin/env bash
set -euo pipefail

echo "Java:"
java -version
echo "Node:"
node --version
echo "pnpm:"
pnpm --version

if [ -f plus-ui-6.X-Vue/pnpm-lock.yaml ]; then
  cd plus-ui-6.X-Vue
  pnpm install --frozen-lockfile
fi

echo
echo "Codespaces 初始化完成。"
echo "启动后端前，请在 Codespaces Secrets 中配置 DB_URL、DB_USERNAME、DB_PASSWORD、REDIS_HOST、REDIS_PORT、REDIS_PASSWORD。"
