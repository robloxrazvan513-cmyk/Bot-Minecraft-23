# HunternetworkBot

Plugin Paper/Spigot pentru Minecraft 1.21.11, Java 21. JDA ruleaza in procesul serverului ca integrare Discord si nu creeaza un cont/player Minecraft.

## Comenzi Discord
- `/start`: confirma ca serverul este pornit. Un plugin incarcat intr-un server oprit nu poate porni acel proces; foloseste Pterodactyl sau un serviciu extern.
- `/rest`: executa valoarea din `restart-command` prin consola Bukkit.
- `/stop`: apeleaza `Bukkit.shutdown()`.

Doar membrii cu rolul din `allowed-role-id` pot folosi comenzile. Raspunsurile de eroare sunt efemere.

## Configurare
1. Creeaza aplicatia si botul in Discord Developer Portal.
2. Copiaza tokenul botului, Guild ID si Role ID in `plugins/HunternetworkBot/config.yml`.
3. Nu publica tokenul. Daca a fost expus, regenereaza-l imediat.
4. Invita botul pe Discord cu permisiunea `applications.commands` si `bot`; nu este necesar sa activezi Message Content Intent.
5. Porneste/re porneste serverul. Comenzile slash sunt inregistrate pe guild la conectarea botului.

## Compilare
Necesita JDK 21 si Maven 3.9+:
```bash
mvn clean package
```
JAR-ul rezultat: `target/HunternetworkBot-1.0.0.jar`.

Copiaza JAR-ul in folderul `plugins/`, porneste serverul o data, editeaza `plugins/HunternetworkBot/config.yml`, apoi reporneste.

## Restart corect
`/rest` trimite comanda configurata. Pentru Spigot, seteaza in `spigot.yml`:
```yaml
settings:
  restart-script: ./start.sh
```
Verifica structura existenta din spigot.yml si pastreaza celelalte setari. Comanda `restart` depinde de configurarea restart-script a serverului.

## Pornire automata Linux (exemplu start.sh)
Ruleaza din folderul serverului:
```bash
#!/usr/bin/env bash
cd /opt/minecraft/server || exit 1
while true; do
  java -Xms2G -Xmx4G -jar paper.jar nogui
  echo "Serverul s-a oprit. Repornire in 5 secunde..."
  sleep 5
done
```
Apoi:
```bash
chmod +x start.sh
./start.sh
```
Pentru productie, systemd este preferabil: configureaza un serviciu cu `ExecStart=/opt/minecraft/server/start.sh`, `Restart=always` si `RestartSec=5`. Nu rula simultan doua mecanisme de auto-restart.

## /register si /login
Acest plugin nu inregistreaza si nu modifica comenzile de autentificare Minecraft. Pastreaza pluginul de login existent (de exemplu AuthMe/nLogin); comenzile sale `/register` si `/login` functioneaza separat.

## Siguranta
Tokenul Discord este o parola. Nu-l pune in README, commit-uri publice, screenshoturi sau mesaje. Daca ajunge public, regenereaza-l in Developer Portal.
