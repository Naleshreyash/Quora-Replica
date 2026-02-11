#!/bin/bash

echo "=================================================================================================="
echo "  MySQL Real-Time Monitor (Ctrl+C to stop)"
echo "=================================================================================================="
printf "%-10s | %-12s | %-10s | %-10s | %-10s | %-10s\n" \
       "Time" "Connections" "Running" "Slow Qry" "Row Locks" "QPS (Approx)"
echo "--------------------------------------------------------------------------------------------------"

# Initialize previous QPS counter
PREV_Q=$(mysql -N -e "SHOW GLOBAL STATUS LIKE 'Questions';" | awk '{print $2}')

while true; do
    STATS=$(mysql -N -e "
        SHOW GLOBAL STATUS WHERE Variable_name IN
        ('Threads_connected', 'Threads_running', 'Slow_queries',
         'Innodb_row_lock_waits', 'Questions');
    ")

    CONN=$(echo "$STATS" | awk '$1=="Threads_connected"{print $2}')
    RUN=$(echo "$STATS" | awk '$1=="Threads_running"{print $2}')
    SLOW=$(echo "$STATS" | awk '$1=="Slow_queries"{print $2}')
    LOCKS=$(echo "$STATS" | awk '$1=="Innodb_row_lock_waits"{print $2}')
    CURR_Q=$(echo "$STATS" | awk '$1=="Questions"{print $2}')

    QPS=$((CURR_Q - PREV_Q))
    PREV_Q=$CURR_Q

    TIMESTAMP=$(date +"%H:%M:%S")
    printf "%-10s | %-12s | %-10s | %-10s | %-10s | %-10s\n" \
           "$TIMESTAMP" "$CONN" "$RUN" "$SLOW" "$LOCKS" "$QPS"

    sleep 1
done
