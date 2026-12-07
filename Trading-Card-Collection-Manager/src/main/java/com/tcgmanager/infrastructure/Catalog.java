package com.tcgmanager.infrastructure;

/** Proxy pattern: Subject. Implemented by RealCatalog and CatalogProxy. */
public interface Catalog extends CatalogReader, CatalogWriter {
}
