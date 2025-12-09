import requests
import json
import os

# Cargar token desde archivo .env
with open('.env', 'r') as f:
    for line in f:
        if line.startswith('GITHUB_PERSONAL_ACCESS_TOKEN='):
            token = line.split('=', 1)[1].strip()
            break

# Configuración del repositorio
repo_data = {
    "name": "proyecto_1_IA_amazon_q",
    "description": "Proyecto de capacitación con Amazon Q e IA",
    "private": False,
    "auto_init": True
}

# Headers para la API
headers = {
    "Authorization": f"token {token}",
    "Accept": "application/vnd.github.v3+json"
}

# Crear repositorio
response = requests.post(
    "https://api.github.com/user/repos",
    headers=headers,
    json=repo_data
)

if response.status_code == 201:
    repo_info = response.json()
    print(f"✅ Repositorio creado exitosamente!")
    print(f"📁 Nombre: {repo_info['name']}")
    print(f"🔗 URL: {repo_info['html_url']}")
    print(f"📋 Clone URL: {repo_info['clone_url']}")
else:
    print(f"❌ Error al crear repositorio: {response.status_code}")
    print(f"Mensaje: {response.json().get('message', 'Error desconocido')}")