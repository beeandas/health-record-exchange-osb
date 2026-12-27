# Health Record Exchange Prototype

> In progress: the OSB pipeline and end-to-end testing are not complete.
> Synthetic data only. No authentication yet. Do not expose to a network.

## Problem
Systems sharing patient documents need consistent validation, consent
enforcement and an audit trail. This prototype models one SOAP entry point for that.

## Architecture
SOAP client -> OSB (validate, consent, route) -> Spring Boot -> PostgreSQL

## Operations
uploadDocument, getDocumentList, getDocument, getMedicareSummary

## Tech stack
Oracle Service Bus 14.1.2, Java 17, Spring Boot 3, PostgreSQL 16, XSD, XQuery, Docker

## Setup
See [SETUP-MAC.md](SETUP-MAC.md).