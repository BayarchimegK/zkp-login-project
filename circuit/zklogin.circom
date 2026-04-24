pragma circom 2.1.6;

include "circomlib/circuits/poseidon.circom";

template ZkLogin(depth) {

    signal input secret;
    signal input salt;

    signal input pathElements[depth];
    signal input pathIndices[depth];

    signal input root;
    signal input externalNullifier;

    signal output nullifierHash;
    signal output identityHash;

    // identity = Poseidon(secret, salt)
    component p1 = Poseidon(2);
    p1.inputs[0] <== secret;
    p1.inputs[1] <== salt;

    identityHash <== p1.out;

    // commitment = Poseidon(identity, 0)
    component p2 = Poseidon(2);
    p2.inputs[0] <== identityHash;
    p2.inputs[1] <== 0;

    signal commitment;
    commitment <== p2.out;

    // TEMP: root must equal commitment
    root === commitment;

    // nullifier = Poseidon(identity, externalNullifier)
    component p3 = Poseidon(2);
    p3.inputs[0] <== identityHash;
    p3.inputs[1] <== externalNullifier;

    nullifierHash <== p3.out;
}

component main {public [root, externalNullifier]} = ZkLogin(20);