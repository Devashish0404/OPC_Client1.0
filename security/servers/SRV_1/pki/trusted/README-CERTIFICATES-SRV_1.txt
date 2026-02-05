OPC UA Client Certificate Setup Instructions
============================================
Server: Test OPC UA Server
Endpoint: opc.tcp://Dhruv-PC:49320

1. Place server certificates in this folder:
   E:\Spring\client\.\security\servers\SRV_1\pki\trusted\certs

2. Supported formats:
   - .der (Binary DER encoded)
   - .crt (PEM encoded)
   - .pem (PEM encoded)

3. Getting server certificate:
   - Connect to the server using another client
   - Export the server certificate from server configuration
   - Copy to the above folder

4. For testing without certificates:
   - Set securityPolicy=None when registering the server
   - Use anonymous authentication

Current security policy: basic256sha256

5. After adding certificate:
   - The system will automatically detect and retry connection
   - Check application logs for connection status
