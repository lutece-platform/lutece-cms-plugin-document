-- liquibase formatted sql
--
-- Brings a database of the released 7.0.0 to 7.0.1. These changes were first written in update_db_core_document-6.0.1-7.0.0.sql, after
-- 7.0.0 was built: a database already at 7.0.0 never runs a script whose target is 7.0.0 or below. The guards mark a change that is
-- already there as ran.
--

-- changeset document:update_db_core_document-7.0.0-7.0.1.sql-rev1.sql
-- preconditions onFail:MARK_RAN onError:HALT
-- comment The icons of the admin features are Tabler classes since 6.0.0 (init_core_document.sql), and the images of images/admin/skin/plugins/document/ are no longer shipped: a site upgraded from v7 kept the former paths, each one a 404 in the admin menu. Only the former default value is replaced, an icon a site chose itself is kept
-- precondition-sql-check expectedResult:1 SELECT CASE WHEN COUNT(*) > 0 THEN 1 ELSE 0 END FROM core_admin_right WHERE plugin_name = 'document' AND icon_url LIKE 'images/admin/skin/plugins/document/%'
-- comment formerly update_db_core_document-6.0.1-7.0.0.sql-rev8.sql
UPDATE core_admin_right SET icon_url = 'ti ti-file-info' WHERE id_right = 'DOCUMENT_TYPES_MANAGEMENT' AND icon_url = 'images/admin/skin/plugins/document/manage_document_types.png';
UPDATE core_admin_right SET icon_url = 'ti ti-file-description' WHERE id_right = 'DOCUMENT_MANAGEMENT' AND icon_url = 'images/admin/skin/plugins/document/manage_documents.png';
UPDATE core_admin_right SET icon_url = 'ti ti-reorder' WHERE id_right = 'DOCUMENT_RULES_MANAGEMENT' AND icon_url = 'images/admin/skin/plugins/document/manage_rules.png';
UPDATE core_admin_right SET icon_url = 'ti ti-bookmarks' WHERE id_right = 'DOCUMENT_CATEGORY_MANAGEMENT' AND icon_url = 'images/admin/skin/plugins/document/manage_category.png';
