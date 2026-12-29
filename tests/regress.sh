#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
source tests/host.sh
mkdir -p /tmp/classes
compile Web.java Research.java Followup.java Visuals.java Evidence.java tests/Extraction*.java Utterance.java tests/VoiceFrames.java Cross.java tests/CrossCheck.java
runhost VoiceFrames
runhost CrossCheck
runhost Extraction9
runhost Extraction10
runhost Extraction11
runhost Extraction12
runhost Extraction13
runhost Extraction14
runhost Extraction15
runhost Extraction16
runhost Extraction17
runhost Extraction18
runhost Extraction19
runhost Extraction20
runhost Extraction21
runhost Extraction22
runhost Extraction23
runhost Extraction24
runhost Extraction25
runhost Extraction26
runhost Extraction27
runhost Extraction28
runhost Extraction29
runhost Extraction30
runhost Extraction31
runhost Extraction32
runhost Extraction33
runhost Extraction34
runhost Extraction35
runhost Extraction36
runhost Extraction37
runhost Extraction38
runhost Extraction39
runhost Extraction41
runhost Extraction42
runhost Extraction43
runhost Extraction44
runhost Extraction45
runhost Extraction46
runhost Extraction47
runhost Extraction48
runhost Extraction49
runhost Extraction50
runhost Extraction51
runhost Extraction52
runhost Extraction53
runhost Extraction54
runhost Extraction55
runhost Extraction56
runhost Extraction57
runhost Extraction58
runhost Extraction59
runhost Extraction60
runhost Extraction61
runhost Extraction62
runhost Extraction63
runhost Extraction64
runhost Extraction65
runhost Extraction66
runhost Extraction67
runhost Extraction68
runhost Extraction69
runhost Extraction70
runhost Extraction71
runhost Extraction72
runhost Extraction73
runhost Extraction74
runhost Extraction75
runhost Extraction76
runhost Extraction77
runhost Extraction78
runhost Extraction79
runhost Extraction80
runhost Extraction81
runhost Extraction82
runhost Extraction83
runhost Extraction84
runhost Extraction85
for suite in test.py test_images.py test_brief.py
do
 python "$suite"
done
