# Mini health record exchange (synthetic data only)

SOAP client -> OSB (validate, consent, route) -> Spring Boot -> PostgreSQL

**Warning:** this first version has no authentication. The caller's HPI-O and HPI-I are read
from the message and trusted. Never use real patient data or expose it to a network.

## 1. The idea
Think of a hospital records counter:
| Part | Role | Files |
|---|---|---|
| WSDL | Menu: which operations a client may call | osb/wsdl |
| XSD | Form rules: which fields, what format | osb/xsd |
| OSB pipeline | Clerk: checks the form and permission, sends it to the right desk | built in section 4 |
| XQuery | Clerk's small tools: check digits, rewrite XML | osb/xquery |
| Spring Boot | The desks that do the work | backend |
| PostgreSQL | Filing cabinet and logbook | db/schema.sql |

OSB holds the flow. Spring Boot holds the data rules. Only Spring Boot touches the database.
Internally everything is XML over HTTP POST, which keeps OSB simple (JSON can come later).

## 2. Each file
- **schema.sql**: `patient` (lock flag), `access_block` (blocked organisations), `document`
  (file as BYTEA plus SHA-256), `medicare_summary` (mock), `audit_event` (a trigger rejects edits
  and deletes; a database owner could still remove the trigger).
- **Messages.java**: Java records matching the XML. `byte[]` fields are Base64 decoded automatically.
- **ConsentController**: denies unknown patients, locked records and blocked organisations.
- **DocumentController**: upload, list, get. `UNIQUE(hpio, request_id)` means a retried upload
  returns the same document instead of a copy.
- **MedicareController**: returns mock Medicare/PBS rows.
- **AuditController**: adds one audit row.
- **checkIdentifiers.xqy**: Luhn check digit on the three identifiers.
- **toSoapResponse.xqy**: turns backend `<result>` into `<mhr:xxxResponse>`.
- **auditRequest.xqy**, **soapFault.xqy**: build the audit message and the safe error.

## 3. Run the database and backend
Needs Docker, Java 17+, Maven. From the project root:

    docker compose up -d
    cd backend && mvn spring-boot:run
    sh test/backend-only.sh        # second terminal, from the project root

## 4. Build the OSB part (JDeveloper or OSB console)
OSB project files are tool-generated, so create them with these steps.

### 4.1 Project
Create Service Bus project `MHRDemo`. Add folders `wsdl`, `xsd`, `xquery`, `proxy`,
`pipeline`, `business`. Import the files from `osb/` into the folders of the same name
(keep `wsdl` and `xsd` as siblings, because the WSDL imports `../xsd/document.xsd`).

### 4.2 Business services (OSB's address book for the backend)
Six of them. Type **Any XML**, transport **http**, method **POST**, retry count 0,
connection timeout 5 s, read timeout 30 s.

| Name | URL |
|---|---|
| ConsentBS | http://localhost:8081/consent/check |
| UploadBS | http://localhost:8081/documents/upload |
| ListBS | http://localhost:8081/documents/list |
| GetBS | http://localhost:8081/documents/get |
| MedicareBS | http://localhost:8081/medicare/summary |
| AuditBS | http://localhost:8081/audit |

The backend listens on 127.0.0.1, so this assumes OSB runs on the same machine.

### 4.3 Proxy and pipeline
Create a pipeline from `DocumentService.wsdl` (SOAP 1.2) and a proxy service in front of it
with endpoint `/osb/v1/b2b/document`. Declare `mhr` = `urn:demo:mhr:v1` in expressions.

**Pipeline pair, request side, stage `Validate`**
1. Assign `$body/*[1]` to `request`.
2. Assign `local-name($request)` to `operation`.
3. If-Then on `$operation`, one branch for each of the four `...Request` names. In each:
   Validate XPath `.` in variable `request` against that element in `document.xsd`.
   Else branch: Raise Error, code `MHR-UNSUPPORTED`.
4. Assign the XQuery resource `checkIdentifiers` (bind `request` = `$request`) to `idsOk`.
5. If `not($idsOk)`: Raise Error, code `MHR-400`.

**Stage `Consent`**
1. Service Callout to `ConsentBS`, payload document.
   Request variable `consentReq`, response variable `consentResult`.
   In the callout's request actions, assign to `consentReq`:
   `<consentRequest><ihi>{string($request/mhr:ihi)}</ihi><hpio>{string($request/mhr:hpio)}</hpio></consentRequest>`
2. If `string($consentResult//allowed) != "true"`: Raise Error, code `MHR-403`.

**Route node (content-based routing)**: add a Routing Table on `$operation`.
| Case (= value) | Route to |
|---|---|
| "uploadDocumentRequest" | UploadBS |
| "getDocumentListRequest" | ListBS |
| "getDocumentRequest" | GetBS |
| "getMedicareSummaryRequest" | MedicareBS |

In every case, request action: Replace, variable `body`, XPath `.`, value `$request`,
**Replace node contents**.

**Response actions (same in every case)**
1. Assign `toSoapResponse` (bind `operation` = `$operation`, `backend` = `$body/*[1]`) to `response`.
2. Assign `auditRequest` (bind `request` = `$request`, `outcome` = `"SUCCESS"`) to `auditReq`.
3. Service Callout `AuditBS` with `auditReq`, response variable `auditRes`.
4. Replace node contents of `body` with `$response`.

**Pipeline error handler (one stage)**
1. Assign `string($fault/*:errorCode)` to `code`.
2. Assign to `outcome`:
   `if ($code = "MHR-403") then "DENIED" else if ($code = ("MHR-400","BEA-382505")) then "REJECTED" else "ERROR"`
3. Build `auditReq` and call `AuditBS` as above, using `$outcome`.
4. Assign `soapFault` (bind `code` = `$code`) to `faultBody`.
5. Replace node contents of `body` with `$faultBody`.
6. Reply **With Failure**.

Activate the session.

## 5. Test
    curl -s -H 'Content-Type: application/soap+xml' --data-binary @test/1-upload.xml \
      http://localhost:7001/osb/v1/b2b/document

| File | Expected |
|---|---|
| 1-upload | STORED (again: ALREADY_STORED) |
| 2-list | one document; copy its documentId into 3-get.xml |
| 3-get | FOUND with Base64 content |
| 4-medicare | two rows |
| 5-denied-locked, 6-denied-blocked | fault "Access denied" |
| 7-bad-ihi | fault "Invalid healthcare identifier" |

See the logbook:

    docker compose exec postgres psql -U mhr -c 'select * from audit_event order by id'

## 6. Follow one upload
1. Client posts the SOAP envelope to the proxy.
2. Pipeline checks it against the XSD, then the check digits.
3. OSB asks ConsentBS; a "no" stops here.
4. The routing table picks UploadBS.
5. Spring Boot hashes the file and saves it.
6. OSB records SUCCESS in the audit table and returns the SOAP response.

## 7. Known limits, and what to add next
- Authentication: mTLS at NGINX, then OWSM, so HPI-O comes from the certificate.
- Audit is synchronous. If it fails after a save, the client gets an error; resending the same
  requestId is safe. If AuditBS is down, the error handler fails too and OSB returns its own
  default fault. Next step: a persistent JMS queue.
- A SHA-256 hash and the content sit in the same table, so it detects corruption, not a
  malicious database administrator.
- No size limit on uploads, and the CDA content itself is not validated.
- To change the database password, edit both docker-compose.yml and application.properties.
