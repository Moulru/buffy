CP=/tmp/classes:/tmp/sdk/json.jar:/tmp/sdk/okhttp.jar:/tmp/sdk/okio.jar:/tmp/sdk/jsoup.jar
compile(){ java -jar /tmp/sdk/ecj*.jar -nowarn -1.8 -proc:none -cp "$CP" -d /tmp/classes "$@"; }
runhost(){ java -Dhttps.proxyHost=proxy -Dhttps.proxyPort=8080 -cp "$CP" "app.sidekick.guide.$1" "${@:2}"; }
