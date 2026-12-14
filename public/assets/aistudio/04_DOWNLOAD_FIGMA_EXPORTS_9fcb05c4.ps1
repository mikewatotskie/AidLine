$ErrorActionPreference = 'Stop'
$root = Join-Path $PSScriptRoot 'FirstAid_Companion_Design_Exports'
New-Item -ItemType Directory -Force -Path $root | Out-Null
$files = @(
    @{ Name = '01-Emergency-Home.png'; Url = 'https://www.figma.com/api/mcp/asset/b3b00e7f-4300-41d7-9e40-8c2f4a16c486.png' },
    @{ Name = '02-Confirm-911-Call.png'; Url = 'https://www.figma.com/api/mcp/asset/9af2f852-7977-477e-94cf-0e6811e05143.png' },
    @{ Name = '03-First-Aid-Guides.png'; Url = 'https://www.figma.com/api/mcp/asset/46929b85-1ca5-49a6-af6e-25cd214b7aaf.png' },
    @{ Name = '04-Guide-Detail.png'; Url = 'https://www.figma.com/api/mcp/asset/f6d91e0c-2e3d-4e1a-a650-77f2fb6b6e5d.png' },
    @{ Name = '05-FirstAid-AI-Assistant.png'; Url = 'https://www.figma.com/api/mcp/asset/9429c0fd-8ffd-4565-a45a-9a428c067570.png' },
    @{ Name = '06-FirstAid-AI-Response.png'; Url = 'https://www.figma.com/api/mcp/asset/c8c95206-e21d-44ab-9313-15e2a67b4912.png' },
    @{ Name = '07-Household-Setup.png'; Url = 'https://www.figma.com/api/mcp/asset/103fc20a-1ad3-48f1-b43e-0bf92b86dd81.png' },
    @{ Name = '08-72-Hour-Checklist.png'; Url = 'https://www.figma.com/api/mcp/asset/58933586-1ca2-4ae7-8827-bff561a7df3c.png' },
    @{ Name = '09-Checklist-Item-Detail.png'; Url = 'https://www.figma.com/api/mcp/asset/868737fe-a777-4ed4-ab23-1f44490a233c.png' },
    @{ Name = '10-Emergency-Contacts.png'; Url = 'https://www.figma.com/api/mcp/asset/40915d31-ffd4-4af8-abf7-be3706daebc7.png' },
    @{ Name = '11-Confirm-PRC-143-Call.png'; Url = 'https://www.figma.com/api/mcp/asset/30e386fd-5188-41e7-b0a7-c31fb5a55e7c.png' },
    @{ Name = '12-Local-Hospital-Directory.png'; Url = 'https://www.figma.com/api/mcp/asset/3fc48eb2-6360-4582-a64c-aab3c72d893f.png' },
    @{ Name = '13-Offline-Saved-Guides.png'; Url = 'https://www.figma.com/api/mcp/asset/5f517578-ca9e-47ba-bcf8-84b595766ddd.png' },
    @{ Name = '14-Accessibility-Settings.png'; Url = 'https://www.figma.com/api/mcp/asset/4f64d836-04a2-4aeb-85e0-51291743da62.png' },
    @{ Name = '15-Offline-AI-Assistant.png'; Url = 'https://www.figma.com/api/mcp/asset/3da95604-1443-43b3-925a-ce8b6e460179.png' },
    @{ Name = '16-Native-Dialer-Handoff.png'; Url = 'https://www.figma.com/api/mcp/asset/e038f1de-515f-45b7-a09b-cdcee8e86ebd.png' },
    @{ Name = '00-All-16-Screens.pdf'; Url = 'https://www.figma.com/api/mcp/asset/a68497f9-0be5-4a6b-9726-f82cb3b4421f.pdf' }
)
foreach ($f in $files) {
    $target = Join-Path $root $f.Name
    Invoke-WebRequest -Uri $f.Url -OutFile $target -UseBasicParsing
    Write-Host ('Downloaded: ' + $f.Name + ' (' + (Get-Item $target).Length + ' bytes)')
}
$zip = Join-Path $PSScriptRoot 'FirstAid_Companion_Design_Exports.zip'
if (Test-Path $zip) { Remove-Item $zip -Force }
Compress-Archive -Path (Join-Path $root '*') -DestinationPath $zip -CompressionLevel Optimal
Write-Host ('Created: ' + $zip)
Write-Host 'Attach the PDF or PNGs to Google AI Studio together with 01_GOOGLE_AI_STUDIO_BUILD_PROMPT.md.'
