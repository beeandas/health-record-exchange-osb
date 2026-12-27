xquery version "1.0" encoding "utf-8";
(: wraps the backend XML in <mhr:xxxResponse> and puts every element in our namespace :)
declare namespace f = "urn:demo:fn";
declare variable $operation as xs:string external;
declare variable $backend as element() external;

declare function f:ns($e as element()) as element() {
  element { QName("urn:demo:mhr:v1", concat("mhr:", local-name($e))) }
  { for $n in $e/node()
    return if ($n instance of element()) then f:ns($n) else $n }
};

element { QName("urn:demo:mhr:v1", concat("mhr:", replace($operation, "Request$", "Response"))) }
{ for $c in $backend/* return f:ns($c) }
