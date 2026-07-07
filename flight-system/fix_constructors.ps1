$filePath = 'src\main\java\com\flightsystem\service\AviationStackFlightService.java'
$content = [System.IO.File]::ReadAllText($filePath)

# Fix constructor calls
# For constructors inside the list (ending with ),)
$content = $content -replace '("btn btn-sky-navy live-select-btn")\s*\),', ('$1,' + "`n" + '                null,' + "`n" + '                null,' + "`n" + '                null,' + "`n" + '                null' + "`n" + '            ),')

# For the extraction method return statement (ending with );) 
$content = $content -replace '("btn btn-sky-navy live-select-btn")\s*\);', ('$1,' + "`n" + '            null,' + "`n" + '            null,' + "`n" + '            null,' + "`n" + '            null' + "`n" + '        );')

[System.IO.File]::WriteAllText($filePath, $content)
Write-Host "File updated successfully"
