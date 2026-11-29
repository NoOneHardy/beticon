/**
 * Generic code that belongs to no domain concept: the error contract, the entity base class, the mapper contract and
 * helpers. It depends on no other module and is open, so its sub-packages are visible to every module (ADR 0002).
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package ch.no1hardy.service.shared;

import org.springframework.modulith.ApplicationModule;
