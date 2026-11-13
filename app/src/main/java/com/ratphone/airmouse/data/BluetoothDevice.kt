package com.ratphone.airmouse.data

data class BluetoothDevice(
    val name: String,
    val address: String
) {
    override fun toString(): String {
        return "$name ($address)"
    }
}
