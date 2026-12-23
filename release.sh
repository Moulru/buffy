#!/usr/bin/env bash
# Run after tests, a signed compact build and a push to main.
set -euo pipefail
repo=Moulru/buffy
apk=out/Buffy.apk
tools=${SDK:-/tmp/sdk}/android-15
commit=$(git rev-parse HEAD)
test -z "$(git status --porcelain --untracked-files=no)"
test "$(gh api repos/$repo/commits/main --jq .sha)" = "$commit"
version=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
tag=v$version
"$tools/apksigner" verify --print-certs "$apk" | grep -F 'SHA-256 digest: 3caba2d66482f5a4d690ac6e66ce0d0fa1437c66dc7d87c774ab80bc62d2e370'
"$tools/aapt" dump badging "$apk" | grep "^package: name='app.sidekick.guide' .*versionName='$version' "
python3 - <<'PY'
from zipfile import ZipFile
from pathlib import Path
with ZipFile('out/Buffy.apk') as z:
    assert z.testzip() is None and 'assets/q.gguf' not in z.namelist()
    for path in Path('assets').iterdir():
        if path.is_file():
            assert path.read_bytes()==z.read(str(path)),path
PY
sum=$(sha256sum "$apk" | cut -d' ' -f1)
old=$(gh api "repos/$repo/releases?per_page=100" --paginate --jq '.[] | select(.draft==false and .prerelease==false) | [.id,.tag_name] | @tsv')
notes="Android 9+ · arm64-v8a

${RELEASE_NOTES:-게임 공략 검색과 한 화면 표시 개선}

처음에는 앱에서 ‘동의하고 AI 설치 및 시작’을 선택하세요. 로컬 모델 약 1.11GB를 별도로 내려받습니다.

[설치 안내](https://github.com/$repo#readme) · [모델](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF)

SHA-256 \`$sum\`"
gh release create "$tag" "$apk" -R "$repo" --target "$commit" --title "Buffy $tag" --notes "$notes" --latest
data=$(gh api "repos/$repo/releases/latest")
test "$(jq -r .tag_name <<<"$data")" = "$tag"
test "$(jq -r '.assets[]|select(.name=="Buffy.apk" and .state=="uploaded")|.size' <<<"$data")" = "$(stat -c%s "$apk")"
digest=$(jq -r '.assets[]|select(.name=="Buffy.apk")|.digest // ""' <<<"$data")
if [[ -z $digest ]]; then
 downloaded=$(gh release download "$tag" -R "$repo" -p Buffy.apk -O - | sha256sum | cut -d' ' -f1)
 test "$downloaded" = "$sum"
else
 test "$digest" = "sha256:$sum"
fi
# Keep commits, tags, drafts and unrelated releases. Only prune older versioned releases.
while IFS=$'\t' read -r id prior; do
 [[ $prior =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ && $prior != "$tag" ]] || continue
 [[ $(printf '%s\n' "$tag" "$prior" | sort -V | tail -1) == "$tag" ]] || continue
 gh api --method DELETE "repos/$repo/releases/$id"
done <<<"$old"
