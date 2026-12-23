@file:Suppress("PackageDirectoryMismatch")

package org.briarproject.briar.desktop.contact

/*
 * Old names for three classes that now live in
 * com.zoffcc.applications.trifa.lists
 *
 * MainActivity.kt and TrifaToxService.kt must not be changed, and they
 * still import the three classes under the old package name. These
 * typealiases make the old names point to the moved classes.
 *
 * New code must import the classes from com.zoffcc.applications.trifa.lists.
 * When the two files import the new names, this file can be deleted.
 */

typealias ContactItem = com.zoffcc.applications.trifa.lists.ContactItem
typealias GroupItem = com.zoffcc.applications.trifa.lists.GroupItem
typealias GroupPeerItem = com.zoffcc.applications.trifa.lists.GroupPeerItem
