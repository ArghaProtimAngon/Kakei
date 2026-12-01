// Run inside Firebase Auth and Firestore emulators, Node 20+.
import assert from 'node:assert/strict';
const project = process.env.GCLOUD_PROJECT || 'demo-kakei';
const authHost = process.env.FIREBASE_AUTH_EMULATOR_HOST;
const dbHost = process.env.FIRESTORE_EMULATOR_HOST;
assert(authHost && dbHost && project.startsWith('demo-'), 'Use the demo emulators');
async function account(name) {
  const res = await fetch(`http://${authHost}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo`, {
    method: 'POST', headers: {'Content-Type':'application/json'},
    body: JSON.stringify({email: name + Date.now() + '@example.test', password:'test-password', returnSecureToken:true})
  });
  assert.equal(res.status, 200);
  return res.json();
}
const [a,b] = await Promise.all([account('alice'), account('bob')]);
const data = {fields:{title:{stringValue:'Statement'},category:{stringValue:'Card'},yen:{integerValue:'10000'},
  kind:{stringValue:'Bill'},scheduled:{stringValue:'2026-12-20'},actual:{nullValue:null},include:{booleanValue:false}}};
function call(user, owner, method, path, body) {
  const url = `http://${dbHost}/v1/projects/${project}/databases/(default)/documents/users/${owner.localId}/entries${path}`;
  return fetch(url, {method,headers:{'Content-Type':'application/json',...(user && {Authorization:'Bearer '+user.idToken})},
    body:body && JSON.stringify(body)}).then(r => r.status);
}
for (const [owner,other] of [[a,b],[b,a]]) {
  assert.equal(await call(owner,owner,'PATCH','/test',data),200);
  assert.equal(await call(owner,owner,'GET','/test'),200);
  for (const [method,path,body] of [['GET','/test'],['GET',''],['PATCH','/other',data],['PATCH','/test',data],['DELETE','/test']])
    assert.equal(await call(other,owner,method,path,body),403);
  assert.equal(await call(null,owner,'GET','/test'),403);
  const paid = structuredClone(data);
  paid.fields.actual = {stringValue:'2027-01-03'};
  assert.equal(await call(owner,owner,'PATCH','/test',paid),200);
  assert.equal(await call(owner,owner,'PATCH','/test',data),403);
}
console.log('PASS: two authenticated owners, cross-account read/list/write/delete, anonymous denial, immutable completion');
