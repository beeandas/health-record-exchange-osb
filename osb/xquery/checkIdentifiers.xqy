xquery version "1.0" encoding "utf-8";
(: true() only if IHI, HPI-O and HPI-I all pass the Luhn check digit :)
declare namespace mhr = "urn:demo:mhr:v1";
declare namespace f = "urn:demo:fn";
declare variable $request as element() external;

declare function f:luhn($id as xs:string) as xs:boolean {
  matches($id, "^[0-9]{16}$") and
  sum(for $i in 1 to 16
      let $d := xs:integer(substring($id, $i, 1)) * (if ($i mod 2 = 1) then 2 else 1)
      return if ($d > 9) then $d - 9 else $d) mod 10 = 0
};

f:luhn(string($request/mhr:ihi)) and
f:luhn(string($request/mhr:hpio)) and
f:luhn(string($request/mhr:hpii))
