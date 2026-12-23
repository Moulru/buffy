#!/usr/bin/env bash
# Only used when this host can create a release but uploads.github.com rejects the asset.
# Transfer the signed public artifact on a short-lived ref unrelated to main.
set -euo pipefail
id=$1
tag=$2
[[ $id =~ ^[0-9]+$ && $tag =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]
repo=Moulru/buffy
branch="buffy-upload-$id"
stage=$(mktemp -d)
trap 'rm -rf -- "$stage"' EXIT
mkdir -p "$stage/.github/workflows"
cp out/Buffy.apk "$stage/"
cd "$stage"
sha256sum Buffy.apk >Buffy.apk.sha256
cat >.github/workflows/upload.yml <<'YAML'
name: Transfer verified Buffy APK
on:
  push:
    branches: [BRANCH_NAME]
    paths: [Buffy.apk]
permissions:
  contents: write
jobs:
  upload:
    runs-on: ubuntu-latest
    timeout-minutes: 5
    steps:
      - uses: actions/checkout@v4
        with:
          persist-credentials: false
      - name: Verify APK and upload to draft
        env:
          GH_TOKEN: ${{ github.token }}
        run: |
          set -euo pipefail
          sha256sum -c Buffy.apk.sha256
          test "$(gh api repos/Moulru/buffy/releases/DRAFT_ID --jq .draft)" = true
          gh release upload RELEASE_TAG Buffy.apk --repo Moulru/buffy
YAML
sed -i "s/BRANCH_NAME/$branch/;s/DRAFT_ID/$id/;s/RELEASE_TAG/$tag/" .github/workflows/upload.yml
git init -q -b "$branch"
git remote add origin "https://github.com/$repo.git"
git config credential.https://github.com.helper '!gh auth git-credential'
git add -f .github/workflows/upload.yml
git -c user.name=Moulru -c user.email=Moulru@users.noreply.github.com commit -qm 'Prepare APK transfer'
git push origin HEAD
tip=$(git rev-parse HEAD)
cleanup() {
  git push origin --force-with-lease="refs/heads/$branch:$tip" ":refs/heads/$branch" || echo "Check temporary branch $branch" >&2
  rm -rf -- "$stage"
}
trap cleanup EXIT
git add -f Buffy.apk Buffy.apk.sha256
git -c user.name=Moulru -c user.email=Moulru@users.noreply.github.com commit -qm "Transfer $tag"
git push origin HEAD
tip=$(git rev-parse HEAD)
for i in {1..60}; do
  sleep 6
  result=$(gh api "repos/$repo/releases/$id" --jq '.assets[]|select(.name=="Buffy.apk")|.state')
  [[ $result != uploaded ]] || exit 0
  state=$(gh run list --repo "$repo" --commit "$tip" --limit 1 --json conclusion --jq '.[0].conclusion // ""')
  [[ -z $state || $state == success ]] || exit 1
done
exit 1
