#!/bin/sh
# Tests Spring Boot + PostgreSQL before OSB exists. Run from the project root.
for op in consent/check documents/upload documents/list medicare/summary; do
  f=test/1-upload.xml
  body=$(sed -n '/<mhr:uploadDocumentRequest>/,/<\/mhr:uploadDocumentRequest>/p' $f | sed 's/mhr://g')
  echo "== $op"
  curl -s -H 'Content-Type: application/xml' --data "$body" http://localhost:8081/$op; echo
done
