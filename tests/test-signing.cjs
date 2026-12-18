// Exercise the offline page with Web Crypto, without writing a permanent key.
const fs = require('node:fs');
const assert = require('node:assert/strict');
const { X509Certificate, createPrivateKey } = require('node:crypto');
const elements = new Map();
const document = {
    getElementById(id) {
        if (!elements.has(id)) elements.set(id, {});
        return elements.get(id);
    }
};
const source = fs.readFileSync('tools/NoUpgrade-signing.html','utf8').split('<script>')[1].split('</script>')[0];
const run = new Function('document', 'window', source + '\nreturn generate();');
(async () => {
    await run(document, {crypto});
    const value = await (await fetch(elements.get('save').href)).text();
    const [key, cert] = value.split(':').map(v => Buffer.from(v,'base64'));
    const x = new X509Certificate(cert);
    assert(x.verify(x.publicKey));
    assert(x.checkPrivateKey(createPrivateKey({key,format:'der',type:'pkcs8'})));
    assert.equal(x.fingerprint256.replaceAll(':','').toLowerCase(), elements.get('digest').textContent);
    if (!process.stdout.isTTY) process.stdout.write(value);
})();
