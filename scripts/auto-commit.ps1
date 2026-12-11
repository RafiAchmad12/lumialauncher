param(
    [ValidateSet("feat", "fix", "chore", "docs", "refactor", "perf", "style", "test", "build", "ci")]
    [string]$Type,
    [string]$Scope,
    [string]$Message
)

$status = git status --porcelain
if (-not $status) {
    Write-Host "No changes to commit."
    exit 0
}

if (-not $Type) {
    if ($status -match "RELEASE_GUIDE|README|\.md$") {
        $Type = "docs"
    } elseif ($status -match "\.githooks|\.gitignore|build\.gradle|gradle\.properties|scripts/") {
        $Type = "chore"
    } else {
        $Type = "feat"
    }
}

if (-not $Message) {
    $changedCount = ($status | Measure-Object).Count
    $Message = "update $changedCount file(s)"
}

$header = if ($Scope) { "${Type}(${Scope}): $Message" } else { "${Type}: $Message" }

git add -A
git commit -m $header
