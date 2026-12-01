#!/bin/bash
HOST=$(hostname)
UP=$(uptime -p | sed 's/^up //')
CPU=$(top -bn1 | awk '/Cpu\(s\)/{for(i=1;i<=NF;i++) if($i ~ /id,?$/) printf "%.0f", 100-$(i-1)}')
MEM=$(free | awk '/Mem:/ {printf "%.0f", $3/$2*100}')
DISK=$(df / | awk 'NR==2 {print $5}')
if systemctl is-active --quiet nginx; then NGINX="Running"; else NGINX="Stopped"; fi

echo "Server Health Report"
echo "----------------------"
echo "Hostname : $HOST"
echo "Uptime : $UP"
echo "CPU Usage : ${CPU}%"
echo "Memory Usage : ${MEM}%"
echo "Disk Usage : $DISK"
echo
echo "Services"
echo "Nginx : $NGINX"
echo
echo "Top Processes"
ps -eo comm --sort=-%mem | head -n 6 | tail -n 5
