xquery version "1.0" encoding "utf-8";
(: turns an internal error into a safe SOAP 1.2 fault: no stack traces :)
declare namespace soap = "http://www.w3.org/2003/05/soap-envelope";
declare variable $code as xs:string external;

<soap:Fault>
  <soap:Code>
    <soap:Value>{ if ($code = ("MHR-400", "MHR-403", "BEA-382505")) then "soap:Sender" else "soap:Receiver" }</soap:Value>
  </soap:Code>
  <soap:Reason>
    <soap:Text xml:lang="en">{
      if ($code = "BEA-382505") then "Message failed schema validation"
      else if ($code = "MHR-400") then "Invalid healthcare identifier"
      else if ($code = "MHR-403") then "Access denied"
      else "The request could not be processed"
    }</soap:Text>
  </soap:Reason>
</soap:Fault>
