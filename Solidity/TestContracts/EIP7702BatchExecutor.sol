// SPDX-License-Identifier: MIT
pragma solidity 0.8.35;

contract EIP7702BatchExecutor { 
    uint256 public nonce;

    event BatchExecuted(address indexed userAddress, uint256 nonce);

    struct Call {
        address to;
        uint256 value;
        bytes data;
    }

    /**
     * @notice Executed directly by the EOA wallet when self-sponsoring
     */
    function execute(Call[] calldata calls) external payable {
        // Enforce that only the wallet owner can trigger execution
        require(msg.sender == address(this), "Unauthorized: Only wallet owner");
        _executeBatch(calls);
    }

    /**
     * @notice Executed by a gas relayer / paymaster who pays the transaction fee
     */
    function executeSponsored(
        Call[] calldata calls,
        uint256 deadline,
        bytes calldata signature
    ) external payable {
        require(block.timestamp <= deadline, "Signature expired");
        
        bytes32 digest = keccak256(abi.encode(nonce, calls));
        bytes32 ethSignedMessageHash = keccak256(
            abi.encodePacked("\x19Ethereum Signed Message:\n32", digest)
        );

        // Splitting signature safely
        require(signature.length == 65, "Invalid signature length");
        bytes32 r;
        bytes32 s;
        uint8 v;
        assembly {
            r := calldataload(signature.offset)
            s := calldataload(add(signature.offset, 0x20))
            v := byte(0, calldataload(add(signature.offset, 0x40)))
        }

        // Catching malleable signatures or zero-address return exploits
        require(uint256(s) <= 0x7FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF5D576E7357A4501DDFE92F46681B20A0, "Invalid signature 's' value");
        address recovered = ecrecover(ethSignedMessageHash, v, r, s);
        
        require(recovered != address(0) && recovered == address(this), "Invalid signature");

        _executeBatch(calls);
    }

    function _executeBatch(Call[] calldata calls) internal {
        unchecked { nonce++; } 
        
        uint256 len = calls.length;
        for (uint256 i = 0; i < len; ) {
            Call calldata callItem = calls[i];
            (bool ok, bytes memory ret) = callItem.to.call{value: callItem.value}(callItem.data);
            if (!ok) {
                assembly { revert(add(ret, 32), mload(ret)) }
            }

            unchecked { ++i; }
        }
        
        emit BatchExecuted(msg.sender, nonce - 1);
    }
}