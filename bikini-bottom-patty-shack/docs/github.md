# GitHub handoff

## Open the repository with its commit history

If you're already in the working Git repository, skip this step. From the **extracted ZIP folder containing `patty-shack-history.bundle`**, open PowerShell and run the following. Use a new destination for the clone. The source folder in the ZIP includes the latest edits, including any work awaiting a commit.

```powershell
$capstones = 'C:\pluralsight\capstones'
New-Item -Path $capstones -ItemType Directory -Force | Out-Null
$project = Join-Path $capstones 'bikini-bottom-patty-shack'
$source = (Resolve-Path '.\bikini-bottom-patty-shack').Path
git clone --no-checkout --origin archive --branch main .\patty-shack-history.bundle $project
git -C $project reset --mixed HEAD
Get-ChildItem -LiteralPath $source -Force | Where-Object { $_.Name -notin '.git', 'Bikini-Bottom-Food-Shops.jar' } |
    Copy-Item -Destination $project -Recurse
Set-Location $project
git branch --track feature/patty-shop archive/feature/patty-shop
git branch --track design/checkout-uml archive/design/checkout-uml
git branch --track feature/restaurant-ordering archive/feature/restaurant-ordering
git branch --track feature/storefront-menus archive/feature/storefront-menus
git status --short
```

Open the new project folder in IntelliJ IDEA. `git log --graph --oneline --all` shows the history. The `archive` remote in a bundle clone points to your local backup.

## Publish the public repository

Open the project folder in VS Code. If GitHub CLI is installed, use the VS Code terminal to run these commands. The creation command publishes the project under the account shown by `gh auth status`.

```powershell
gh auth login --scopes project
gh auth status
gh repo create bikini-bottom-patty-shack --public --source=. --remote=origin --push
git push origin feature/patty-shop design/checkout-uml feature/restaurant-ordering feature/storefront-menus
```

If the repository already exists under your own account, verify the owner and contents before connecting it. Alternatively, use **Source Control → Publish to GitHub**, choose the public option, and publish the feature branch too. [GitHub CLI installation](https://cli.github.com/)

## Create the GitHub Project board

The [user stories](stories.csv) contain one row per card. With GitHub CLI authenticated to the repository owner's account, run these from the repository root. Existing CLI sessions may need `gh auth refresh -s project`.

```powershell
$owner = gh api user --jq .login
if ($LASTEXITCODE -ne 0) { throw 'Sign in to GitHub CLI first.' }
$board = gh project create --owner $owner --title 'Bikini Bottom Food Shops' --format json | ConvertFrom-Json
if (!$board.number) { throw 'GitHub did not return a project number.' }
$number = $board.number
gh project link $number --owner $owner --repo "$owner/bikini-bottom-patty-shack"
```

If you already made the project, use its existing number for `$number` and set `$owner` to your GitHub username. Run this block to add missing cards or resume after a partial import.

```powershell
$items = gh project item-list $number --owner $owner --limit 200 --format json | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw 'Could not read the existing project cards.' }
$titles = @($items.items | ForEach-Object { $_.title })
foreach ($story in (Import-Csv .\docs\stories.csv)) {
    if ($titles -contains $story.Title) { continue }
    gh project item-create $number --owner $owner --title $story.Title --body $story.Story
    if ($LASTEXITCODE -ne 0) { throw "Could not add $($story.Title). Rerun this block to resume." }
}
gh project view $number --owner $owner --web
```

In the project, change the view layout to **Board** and group cards by **Status**. Move each card to match its actual progress. You can also create the board on GitHub under **Projects → New project** and add the CSV stories as draft items.
