# Restores the upstream textures (the five crude-drying-rack textures, and since A5.5 the JEI background jei9.png) byte-for-byte from the pinned upstream archive
# (reference/pyrotech-1.12@cf71c26.zip) and verifies them. Needed because the cloud-to-device file transfer adds an
# C2PA metadata chunk to every PNG it copies (KNOWN_ISSUES KI-16); text files are not affected.
#
# Usage (from anywhere):  powershell -ExecutionPolicy Bypass -File tools\restore-upstream-textures.ps1
# Exit code 0 = all restored and verified. Idempotent; verify-a1.ps1 runs it before the JEI client check (step pyrotech-jei).
$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$Zip = Join-Path $Root 'reference\pyrotech-1.12@cf71c26.zip'
$Prefix = 'pyrotech-1.12/src/main/resources/assets/pyrotech/textures/'

# upstream entry -> port path, pinned SHA-256 of the upstream bytes
$Files = @(
  @{ Entry = 'blocks/drying_rack_crude.png'; Dest = 'textures\block\drying_rack_crude.png'; Sha = '10E8C13C7996B90884015D83C57065F42E7A98F689D7CFF85D1D90351953BFD2' },
  @{ Entry = 'items/straw.png';              Dest = 'textures\item\straw.png';              Sha = 'D557E88D3218C2C3C901BA17556DAD28D37C230101C9FC459951D60DD6088DB8' },
  @{ Entry = 'items/plant_fibers.png';       Dest = 'textures\item\plant_fibers.png';       Sha = '17E8FF1C880DA048B30F148B0F9C84547FF49E593387952D8DCF33169FD9D5B9' },
  @{ Entry = 'items/plant_fibers_dried.png'; Dest = 'textures\item\plant_fibers_dried.png'; Sha = '40319C32CDF5EDB605947E370B5222BA527E7B6CEDECB0D4904021A9080C78AD' },
  @{ Entry = 'items/pulp.png';               Dest = 'textures\item\pulp.png';               Sha = 'D062D95C1BF11C23274423AC2C03AAC5616E3806F7C094B6069D85D9DECE4348' },
  @{ Entry = 'gui/jei9.png';                 Dest = 'textures\gui\jei9.png';                Sha = 'B3CDCCCCE83E8D1299E206E8A330556D37B0C663157ACF03F26063398D27CAFF' }
)

if (-not (Test-Path $Zip)) { Write-Host "[FAIL] archive not found: $Zip"; exit 1 }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$sha = [System.Security.Cryptography.SHA256]::Create()
function Hex([byte[]]$b) { ($sha.ComputeHash($b) | ForEach-Object { $_.ToString('X2') }) -join '' }

$archive = [System.IO.Compression.ZipFile]::OpenRead($Zip)
$failures = 0
try {
  foreach ($f in $Files) {
    $entry = $archive.GetEntry($Prefix + $f.Entry)
    if ($null -eq $entry) { Write-Host "[FAIL] $($f.Entry): not in archive"; $failures++; continue }
    $ms = New-Object System.IO.MemoryStream
    $s = $entry.Open(); try { $s.CopyTo($ms) } finally { $s.Dispose() }
    $bytes = $ms.ToArray()
    $entryHash = Hex $bytes
    if ($entryHash -ne $f.Sha) { Write-Host "[FAIL] $($f.Entry): archive entry hash $entryHash differs from the pinned hash"; $failures++; continue }

    $dest = Join-Path $Root ('src\main\resources\assets\pyrotech\' + $f.Dest)
    New-Item -ItemType Directory -Force -Path (Split-Path $dest) | Out-Null
    $before = if (Test-Path $dest) { (Get-Item $dest).Length } else { 'missing' }
    [System.IO.File]::WriteAllBytes($dest, $bytes)
    $written = [System.IO.File]::ReadAllBytes($dest)
    $writtenHash = Hex $written
    if ($writtenHash -eq $f.Sha -and $written.Length -eq $bytes.Length) {
      Write-Host "[PASS] $($f.Dest): $before -> $($written.Length) bytes, SHA-256 $writtenHash (= upstream)"
    } else {
      Write-Host "[FAIL] $($f.Dest): written file hash $writtenHash"; $failures++
    }
  }
} finally { $archive.Dispose() }

if ($failures -eq 0) { Write-Host "All $($Files.Count) textures are byte-identical to pyrotech-1.12@cf71c26."; exit 0 }
Write-Host "$failures texture(s) FAILED"; exit 1
