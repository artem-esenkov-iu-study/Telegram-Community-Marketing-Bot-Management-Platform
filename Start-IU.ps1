param([switch]$SelfTest)
$ErrorActionPreference = 'Stop'

function Get-IUKey([string]$Text) {
    $s = $Text.Trim()
    if ($s -cnotmatch '^[A-Za-z0-9+/]{43}=?$') { return }
    try {
        $bytes = [Convert]::FromBase64String($s.PadRight(44, '='))
        if ($bytes.Length -eq 32) { return [Convert]::ToBase64String($bytes) }
    } catch { return }
}

if ($SelfTest) {
    $sample = [Convert]::ToBase64String([byte[]](0..31))
    foreach ($inputKey in @($sample, $sample.TrimEnd('='), " $sample ")) {
        if ((Get-IUKey $inputKey) -cne $sample) { throw 'Valid key rejected' }
    }
    foreach ($inputKey in @('', 'v', 'vv', 'not-a-key', ('a' * 44), ('?' * 43), ($sample + $sample))) {
        if (Get-IUKey $inputKey) { throw 'Invalid key accepted' }
    }
    Write-Output 'Key format tests passed'
    return
}

if (!(Test-Path -LiteralPath (Join-Path $PSScriptRoot 'pom.xml'))) {
    throw 'Keep Start-IU.ps1 next to pom.xml.'
}
$maven = (Get-Command mvn.cmd).Source
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
[Windows.Forms.Application]::EnableVisualStyles()

$form = New-Object Windows.Forms.Form
$form.Text = 'IU | Start local backend'
$form.StartPosition = 'CenterScreen'
$form.FormBorderStyle = 'FixedDialog'
$form.MaximizeBox = $false
$form.Font = New-Object Drawing.Font('Segoe UI', 10)
$form.ClientSize = New-Object Drawing.Size(520, 423)
$form.AutoScaleMode = 'Dpi'

function Add-IUField($Kind, $Top, $Caption) {
    $field = New-Object "System.Windows.Forms.$Kind"
    $field.SetBounds(22, $Top, 476, 27)
    $field.Text = $Caption
    $form.Controls.Add($field)
    return $field
}
$null = Add-IUField Label 16 'PostgreSQL  /  localhost:5432  /  postgres'
$null = Add-IUField Label 51 'Database password'
$passwordBox = Add-IUField TextBox 78 ''
$null = Add-IUField Label 118 'BOT_ENCRYPTION_KEY  (existing Base64 key, not a bot token)'
$keyBox = Add-IUField TextBox 145 ''
$hint = Add-IUField Label 180 ''
$null = Add-IUField Label 215 'Gemini API key (optional)'
$geminiBox = Add-IUField TextBox 242 ''
$note = Add-IUField Label 288 'Ctrl+V to paste. These fields are not saved to disk.'
$note.Height = 45
$start = Add-IUField Button 343 'Start backend'
$start.SetBounds(22, 343, 306, 45)
$cancel = Add-IUField Button 343 'Cancel'
$cancel.SetBounds(340, 343, 158, 45)
$cancel.DialogResult = 'Cancel'
$form.CancelButton = $cancel
$form.AcceptButton = $start
foreach ($box in @($passwordBox, $keyBox, $geminiBox)) {
    $box.UseSystemPasswordChar = $true
    $box.ShortcutsEnabled = $true
    $box.Add_KeyDown({
        param($sender, $eventArgs)
        if ($eventArgs.Control -and $eventArgs.KeyCode -eq 'V') {
            $eventArgs.SuppressKeyPress = $true
            $sender.Paste()
        }
    })
}
$refresh = {
    $valid = [bool](Get-IUKey $keyBox.Text)
    $start.Enabled = $valid -and $passwordBox.TextLength -gt 0
    $count = $keyBox.Text.Trim().Length
    if ($valid) {
        $hint.ForeColor = [Drawing.Color]::DarkGreen
        $hint.Text = 'Valid format: 32 bytes. Use your original key.'
    } else {
        $hint.ForeColor = [Drawing.Color]::Firebrick
        $hint.Text = "Key length: $count. Expected 43 or 44 Base64 characters."
    }
}
$passwordBox.Add_TextChanged($refresh)
$keyBox.Add_TextChanged($refresh)
$start.Add_Click({ if ($start.Enabled) { $form.DialogResult = 'OK' } })
& $refresh
$form.Add_Shown({ $form.Activate(); $null = $passwordBox.Focus() })
try {
    if ($form.ShowDialog() -ne 'OK') { return }
    $launch = New-Object Diagnostics.ProcessStartInfo
    $launch.UseShellExecute = $false
    $launch.FileName = $env:ComSpec
    $launch.Arguments = '/d /s /c ""' + $maven + '" spring-boot:run"'
    $launch.WorkingDirectory = $PSScriptRoot
    $launch.EnvironmentVariables['DB_URL'] = 'jdbc:postgresql://localhost:5432/Telegram-Community-Marketing-Bot-Management-Platform'
    $launch.EnvironmentVariables['DB_USERNAME'] = 'postgres'
    $launch.EnvironmentVariables['DB_PASSWORD'] = $passwordBox.Text
    $launch.EnvironmentVariables['BOT_ENCRYPTION_KEY'] = Get-IUKey $keyBox.Text
    $launch.EnvironmentVariables['SERVER_ADDRESS'] = '127.0.0.1'
    $launch.EnvironmentVariables.Remove('GEMINI_API_KEY')

    if (-not [string]::IsNullOrWhiteSpace($geminiBox.Text)) {$launch.EnvironmentVariables['GEMINI_API_KEY'] = $geminiBox.Text.Trim()}

    $geminiBox.Clear()
    $passwordBox.Clear()
    $keyBox.Clear()
    $process = [Diagnostics.Process]::Start($launch)
    $launch.EnvironmentVariables.Clear()
} finally {
    $form.Dispose()
}
Write-Host 'Starting Spring Boot. Leave this window open. Ctrl+C to stop.'
try {
    $process.WaitForExit()
    Write-Host 'Backend process ended. Check the Spring Boot log above.'
} finally { $process.Dispose() }

