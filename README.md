# HunternetworkBot 26.4.1

Plugin Paper/Spigot Minecraft 1.21.11, Java 21, JDA 6.2.1. Botul ruleaza in procesul serverului, doar pe Discord; nu creeaza player fals si nu apare in TAB.

## Comenzi Discord
- `/start`: confirma ca serverul este pornit. Daca procesul este oprit, porneste-l din Pterodactyl sau prin SSH/systemd; un plugin nu poate porni propriul proces oprit.
- `/rest`: executa comanda din `restart-command`. Cu scriptul de mai jos, valoarea recomandata este `stop`, iar supraveghetorul reporneste serverul.
- `/stop`: creeaza markerul `plugins/HunternetworkBot/stop-requested` si inchide serverul. Scriptul de supraveghere detecteaza markerul si nu il reporneste.

Doar rolul din `allowed-role-id` poate folosi comenzile; erorile sunt efemere.

## Configurare
Completeaza `plugins/HunternetworkBot/config.yml` cu token, Guild ID si Role ID. Nu publica tokenul. Invita botul cu `bot` si `applications.commands`. Nu este necesar Message Content Intent.

## Build
Necesita JDK 21 si Maven 3.9+:
```bash
mvn clean package
```
JAR: `target/HunternetworkBot-26.4.1.jar`. Copiaza-l in `plugins/`, porneste serverul, completeaza config.yml si reporneste.

## Linux: mentinere 24/7
Salveaza ca `start.sh` in directorul serverului (ajusteaza numele JAR-ului Paper si memoria):
```bash
#!/usr/bin/env bash
cd /opt/minecraft/server || exit 1
while true; do
  java -Xms2G -Xmx4G -jar paper.jar nogui
  if [ -f plugins/HunternetworkBot/stop-requested ]; then
    rm -f plugins/HunternetworkBot/stop-requested
    echo "Oprire intentionata; nu repornesc."
    exit 0
  fi
  echo "Serverul s-a inchis; repornesc in 5 secunde..."
  sleep 5
done
```
Apoi ruleaza `chmod +x start.sh` si porneste cu `./start.sh`. Daca serverul se blocheaza sau se inchide neasteptat, bucla il porneste din nou. Pentru oprire intentionata foloseste `/stop`. Pentru pornire cand este oprit, ruleaza scriptul din nou sau foloseste panoul Pterodactyl.

## Autentificare Minecraft
Pluginul nu modifica `/register` si `/login`; lasa pluginul de autentificare existent (AuthMe/nLogin) sa le gestioneze.
