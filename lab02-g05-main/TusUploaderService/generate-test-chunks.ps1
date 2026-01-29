# Generate test chunk files for TUS upload testing
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$chunkDir = Join-Path $scriptDir "test-chunks"
$dataDir = Join-Path $scriptDir "test-data"

# Create directories if they don't exist
if (-not (Test-Path $chunkDir)) {
    New-Item -ItemType Directory -Path $chunkDir | Out-Null
}
if (-not (Test-Path $dataDir)) {
    New-Item -ItemType Directory -Path $dataDir | Out-Null
}

function Write-AsciiBytes {
    param(
        [string]$Path,
        [char]$Char,
        [int]$Count
    )

    $bytes = [System.Text.Encoding]::ASCII.GetBytes(($Char * $Count))
    [System.IO.File]::WriteAllBytes($Path, $bytes)
}

# Small upload chunks (256 bytes each)
Write-AsciiBytes -Path "$chunkDir\chunk_small_1.bin" -Char 'A' -Count 256
Write-AsciiBytes -Path "$chunkDir\chunk_small_2.bin" -Char 'B' -Count 256
Write-AsciiBytes -Path "$chunkDir\chunk_small_3.bin" -Char 'C' -Count 256
Write-AsciiBytes -Path "$chunkDir\chunk_small_4.bin" -Char 'D' -Count 256

# Backwards-compatible chunk names (same content as small chunks)
Write-AsciiBytes -Path "$chunkDir\chunk1.bin" -Char 'A' -Count 256
Write-AsciiBytes -Path "$chunkDir\chunk2.bin" -Char 'B' -Count 256
Write-AsciiBytes -Path "$chunkDir\chunk3.bin" -Char 'C' -Count 256
Write-AsciiBytes -Path "$chunkDir\chunk4.bin" -Char 'D' -Count 256

# Medium/large sample chunks (used by ad-hoc/manual tests)
Write-AsciiBytes -Path "$chunkDir\chunk_medium_1.bin" -Char 'M' -Count 200
Write-AsciiBytes -Path "$chunkDir\chunk_medium_2.bin" -Char 'N' -Count 200
Write-AsciiBytes -Path "$chunkDir\chunk_medium_3.bin" -Char 'O' -Count 100
Write-AsciiBytes -Path "$chunkDir\chunk_large_1.bin" -Char 'P' -Count 300
Write-AsciiBytes -Path "$chunkDir\chunk_large_2.bin" -Char 'Q' -Count 300

# Partial upload chunk (500 bytes)
Write-AsciiBytes -Path "$chunkDir\chunk_partial.bin" -Char 'X' -Count 500

# Integration workflow chunks (250 bytes each)
Write-AsciiBytes -Path "$chunkDir\chunk_integration1.bin" -Char 'I' -Count 250
Write-AsciiBytes -Path "$chunkDir\chunk_integration2.bin" -Char 'J' -Count 250

# Workflow scenario chunks
Write-AsciiBytes -Path "$chunkDir\chunk_workflow_1.bin" -Char 'A' -Count 200
Write-AsciiBytes -Path "$chunkDir\chunk_workflow_2.bin" -Char 'B' -Count 200
Write-AsciiBytes -Path "$chunkDir\chunk_workflow_3.bin" -Char 'C' -Count 100

# Resume scenario chunks
Write-AsciiBytes -Path "$chunkDir\chunk_resume_1.bin" -Char 'X' -Count 300
Write-AsciiBytes -Path "$chunkDir\chunk_resume_2.bin" -Char 'Y' -Count 300

# Generic test-data chunks used by requests.http
Write-AsciiBytes -Path "$dataDir\chunk1.bin" -Char 'K' -Count 512
Write-AsciiBytes -Path "$dataDir\chunk2.bin" -Char 'L' -Count 512

Write-Host "Test chunk files generated successfully!"

