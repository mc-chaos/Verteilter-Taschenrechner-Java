*** Variables ***
${URL}              http://localhost:8080/
${BROWSER}          chromium
${HEADLESS}         True
${TIMEOUT}          5s

# Real element ids from services/webui/index.html
${OPERAND_A}        id=a
${OPERAND_B}        id=b
${OPERATOR_SELECT}  id=operator
${RESULT_AREA}      id=result-area
${HISTORY_BODY}     css=#history-table tbody

# Localised labels (data-i18n values in services/webui/app.js)
${TITLE_EN}         Distributed Calculator
${TITLE_DE}         Verteilter Taschenrechner
${CALCULATE_EN}     Calculate
${CALCULATE_DE}     Berechnen
