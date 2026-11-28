# TLS

`javax.net.ssl.SSLSocketFactory.getDefault().createSocket(host, port)` returns an `SSLSocket` that
connects and runs the TLS 1.3 handshake on first use. The implementation is [TinyTLS](https://github.com/pschatzmann/TinyTLS),
vendored under `src/tinyjvm/tls/` (Apache-2.0). It is compiled into host builds with `TJVM_WITH_TLS`
(the test runner defines it); devices without it get `UnsupportedOperationException`.

Certificates are verified against the system CA bundle (`/etc/ssl/certs/ca-certificates.crt`). Setting
`tinyjvm.tls.verify=false` turns verification off: the connection is still encrypted, but the server is
not authenticated, so use it for testing only.

Limits: TinyTLS 0.2.0 validates certificate chains that use ECDSA P-256 keys with SHA-256 signatures
and RSA with SHA-256. Public sites whose chains use P-384 keys or SHA-384 signatures (for example
google.com, example.com, letsencrypt.org) fail verification with `SSLHandshakeException`, even though
the handshake and the encrypted exchange work: with verification off, `example.com` returns
`HTTP/1.1 200 OK`. Supporting those chains needs P-384 and SHA-384 in TinyTLS. TLS servers (NanoHTTPD's
HTTPS mode) are not supported: TinyTLS is a client.
