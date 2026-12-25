"""Optional read-only test. Run with a trusted TV's private IPv4 address."""
import http.client
import ipaddress
import sys
from getpass import getpass

ip = ipaddress.IPv4Address(sys.argv[1])
if not ip.is_private or ip.is_loopback or ip.is_link_local:
    sys.exit('Use the LAN address displayed on the TV.')


def call(route, value=''):
    client = http.client.HTTPConnection(str(ip), 8080, timeout=5)
    try:
        client.request('POST' if route != '/' else 'GET', route, headers={
            'Origin': f'http://{ip}:8080', 'X-Remote': value})
        response = client.getresponse()
        return response.status, response.read().decode()
    finally:
        client.close()


status, page = call('/')
assert status == 200 and '选择信号源' in page
assert call('/state')[0] == 401
print('PASS  web page and rejection of unpaired requests')
code = getpass('TV pairing code (Enter to skip paired checks): ')
if code:
    status, token = call('/pair', code)
    assert status == 200, 'Pairing failed'
    status, state = call('/state', token)
    assert status == 200 and len(state.split(',')) == 3
    print('PASS  pairing and volume query')
