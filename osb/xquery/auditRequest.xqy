xquery version "1.0" encoding "utf-8";
declare namespace mhr = "urn:demo:mhr:v1";
declare variable $request as element() external;
declare variable $outcome as xs:string external;

<auditRequest>
  <operation>{ local-name($request) }</operation>
  <ihi>{ substring(string($request/mhr:ihi), 1, 64) }</ihi>
  <hpio>{ substring(string($request/mhr:hpio), 1, 64) }</hpio>
  <hpii>{ substring(string($request/mhr:hpii), 1, 64) }</hpii>
  <outcome>{ $outcome }</outcome>
</auditRequest>
