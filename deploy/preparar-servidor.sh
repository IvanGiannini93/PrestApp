#!/usr/bin/env bash
# Prepara una instancia nueva (Ubuntu 24.04, ej. Lightsail) para PrestApp: swap, Docker con compose, Caddy, AWS CLI
# y la carpeta /opt/prestapp. Se corre una sola vez, como el usuario con sudo (en Lightsail, "ubuntu"):
#   bash deploy/preparar-servidor.sh
# Se puede volver a correr: cada paso ve si ya está hecho. Ver DEPLOY.md, sección «Servidor en AWS Lightsail».
set -euo pipefail

USUARIO="${SUDO_USER:-$USER}"
CARPETA=/opt/prestapp

# 2 GB de swap: compilar las imágenes con --build en una instancia de 2 GB se queda sin memoria sin él.
if ! swapon --show | grep -q .; then
  echo "== Swap de 2 GB"
  sudo fallocate -l 2G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab > /dev/null
fi

echo "== Paquetes (Docker, compose, Caddy, cron)"
sudo apt-get update -q
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -q docker.io docker-compose-v2 docker-buildx caddy git cron
sudo systemctl enable --now docker caddy cron

# AWS CLI, para subir los backups a S3 (deploy/backup.sh).
if ! command -v aws > /dev/null; then
  echo "== AWS CLI"
  sudo snap install aws-cli --classic
fi

# Docker sin sudo para el usuario (vale desde el próximo inicio de sesión).
sudo usermod -aG docker "$USUARIO"

echo "== Carpeta $CARPETA"
sudo mkdir -p "$CARPETA"
sudo chown "$USUARIO":"$USUARIO" "$CARPETA"

echo
echo "Listo. Cerrá la sesión SSH y volvé a entrar (para usar docker sin sudo), y seguí con DEPLOY.md:"
echo "  git clone <repo> $CARPETA && cd $CARPETA && cp .env.example .env"
