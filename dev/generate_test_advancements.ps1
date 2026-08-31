param(
    [string]$WorldPath = (Join-Path $PSScriptRoot '..\run\saves\New World'),
    [int]$IncompleteChapters = 24,
    [int]$CompletedChapters = 24,
    [int]$TasksPerChapter = 0,
    [int[]]$TaskCounts = @(
        6, 8, 10, 12, 14, 16, 18, 20, 24, 30,
        6, 8, 10, 12, 13, 14, 15, 17, 18, 20, 22, 24, 26, 30
    ),
    [switch]$ResetSidebarConfig
)

$ErrorActionPreference = 'Stop'
$world = [System.IO.Path]::GetFullPath($WorldPath)
if (-not (Test-Path -LiteralPath $world -PathType Container)) {
    throw "World directory does not exist: $world"
}

$advancementsRoot = [System.IO.Path]::GetFullPath((Join-Path $world 'data\advancements'))
$output = [System.IO.Path]::GetFullPath((Join-Path $advancementsRoot 'ba_test'))
$expectedPrefix = $advancementsRoot.TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
if (-not $output.StartsWith($expectedPrefix, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Refusing to replace test data outside the world advancement directory: $output"
}
if (Test-Path -LiteralPath $output) {
    Remove-Item -LiteralPath $output -Recurse -Force
}
New-Item -ItemType Directory -Path $output -Force | Out-Null
$utf8 = New-Object System.Text.UTF8Encoding($false)

$icons = @(
    'minecraft:grass', 'minecraft:iron_chestplate', 'minecraft:wooden_pickaxe',
    'minecraft:stone_pickaxe', 'minecraft:lava_bucket', 'minecraft:iron_ingot',
    'minecraft:log', 'minecraft:obsidian', 'minecraft:diamond_chestplate',
    'minecraft:diamond_pickaxe', 'minecraft:enchanted_book', 'minecraft:diamond',
    'minecraft:flint_and_steel', 'minecraft:ender_eye', 'minecraft:end_stone',
    'minecraft:golden_apple', 'minecraft:beacon', 'minecraft:nether_star'
)

function Write-AdvancementJson {
    param([string]$Path, [hashtable]$Value)
    $directory = Split-Path -Parent $Path
    New-Item -ItemType Directory -Path $directory -Force | Out-Null
    $json = $Value | ConvertTo-Json -Depth 20
    [System.IO.File]::WriteAllText($Path, $json + [Environment]::NewLine, $utf8)
}

$chapterCount = $IncompleteChapters + $CompletedChapters
for ($chapterIndex = 1; $chapterIndex -le $chapterCount; $chapterIndex++) {
    $chapterName = 'chapter_{0:D2}' -f $chapterIndex
    $chapterDir = Join-Path $output $chapterName
    $chapterComplete = $chapterIndex -gt $IncompleteChapters
    $chapterTaskCount = if ($TasksPerChapter -gt 0) {
        $TasksPerChapter
    } else {
        $TaskCounts[($chapterIndex - 1) % $TaskCounts.Count]
    }
    $chapterIcon = $icons[($chapterIndex - 1) % $icons.Count]
    $rootTrigger = if ($chapterComplete) { 'minecraft:tick' } else { 'minecraft:impossible' }

    $root = [ordered]@{
        display = [ordered]@{
            icon = [ordered]@{ item = $chapterIcon }
            title = "BA Test Chapter $chapterIndex ($chapterTaskCount tasks)"
            description = if ($chapterComplete) { 'Completed test chapter with varied task count' } else { 'Mixed progress test chapter with varied task count' }
            background = 'minecraft:textures/gui/advancements/backgrounds/stone.png'
            show_toast = $false
            announce_to_chat = $false
        }
        criteria = [ordered]@{
            state = [ordered]@{ trigger = $rootTrigger }
        }
    }
    Write-AdvancementJson (Join-Path $chapterDir 'root.json') $root

    for ($taskIndex = 1; $taskIndex -le $chapterTaskCount; $taskIndex++) {
        $taskName = 'task_{0:D2}' -f $taskIndex
        $taskComplete = $chapterComplete -or $taskIndex -le [Math]::Floor($chapterTaskCount / 2)
        $taskTrigger = if ($taskComplete) { 'minecraft:tick' } else { 'minecraft:impossible' }
        $taskIcon = $icons[($chapterIndex + $taskIndex - 2) % $icons.Count]

        $task = [ordered]@{
            parent = "ba_test:$chapterName/root"
            display = [ordered]@{
                icon = [ordered]@{ item = $taskIcon }
                title = "Test Task $chapterIndex-$taskIndex"
                description = if ($taskComplete) { 'Completed side-list test task' } else { 'Incomplete side-list test task' }
                frame = if (($taskIndex % 7) -eq 0) { 'challenge' } elseif (($taskIndex % 5) -eq 0) { 'goal' } else { 'task' }
                show_toast = $false
                announce_to_chat = $false
                hidden = $false
            }
            criteria = [ordered]@{
                state = [ordered]@{ trigger = $taskTrigger }
            }
        }
        Write-AdvancementJson (Join-Path $chapterDir ($taskName + '.json')) $task

        # A completed, display-less child makes its incomplete parent visible
        # without changing the parent's own completion state.
        if (-not $taskComplete) {
            $marker = [ordered]@{
                parent = "ba_test:$chapterName/$taskName"
                criteria = [ordered]@{
                    reveal = [ordered]@{ trigger = 'minecraft:tick' }
                }
            }
            Write-AdvancementJson (Join-Path $chapterDir ($taskName + '_reveal.json')) $marker
        }
    }
}

if ($ResetSidebarConfig) {
    $sidebarConfig = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\run\config\betteradvancements\sidebar_advancements.json'))
    if (Test-Path -LiteralPath $sidebarConfig -PathType Leaf) {
        Remove-Item -LiteralPath $sidebarConfig -Force
        Write-Output "Removed sidebar config so it can be regenerated: $sidebarConfig"
    }
}

$generatedFiles = (Get-ChildItem -LiteralPath $output -Recurse -File -Filter '*.json' | Measure-Object).Count
Write-Output "Generated $chapterCount test chapters and $generatedFiles advancement files in $output"
Write-Output 'Restart the world (or use /reload, then reconnect) before opening Advancements.'
