import { createContext, useContext, useState, useCallback, type ReactNode } from "react";
import * as db from "@/lib/local-db";
import type { LocalWorker, LocalGardenOwner, LocalRecord, LocalRecordWithRelations } from "@/lib/local-db";

type LocalDataCtx = {
  workers: LocalWorker[];
  gardenOwners: LocalGardenOwner[];
  allRecords: LocalRecord[];
  createWorker: (name: string) => LocalWorker;
  updateWorker: (id: number, name: string) => void;
  deleteWorker: (id: number) => void;
  createGardenOwner: (name: string) => LocalGardenOwner;
  updateGardenOwner: (id: number, name: string) => void;
  deleteGardenOwner: (id: number) => void;
  upsertRecord: (input: { workerId: number; gardenOwnerId: number; date: string; columns: number[][]; colBags?: number[]; colCellBags?: number[][]; jobType?: string | null; calcType?: string | null; pricePerKg?: number; coopWorkerIds?: number[] | null }) => LocalRecordWithRelations;
  updateRecord: (id: number, input: { workerId: number; gardenOwnerId: number; date: string; columns: number[][]; colBags?: number[]; colCellBags?: number[][]; jobType?: string | null; calcType?: string | null; pricePerKg?: number; coopWorkerIds?: number[] | null }) => LocalRecordWithRelations | null;
  snapshotLegacyRecordPrices: (workerId: number, price: number, excludeRecordId?: number) => boolean;
  setDayCoopWorkers: (params: { workerId: number; gardenOwnerId: number; date: string; jobType?: string | null; calcType?: string | null; partnerIds: number[]; fallbackPricePerKg?: number | null }) => { updated: boolean; coopWorkerIds: number[] | undefined };
  deleteRecord: (id: number) => void;
  reloadAll: () => void;
};

const LocalDataContext = createContext<LocalDataCtx | null>(null);

export function LocalDataProvider({ children }: { children: ReactNode }) {
  const [workers, setWorkers] = useState<LocalWorker[]>(() => db.getWorkers());
  const [gardenOwners, setGardenOwners] = useState<LocalGardenOwner[]>(() => db.getGardenOwners());
  const [allRecords, setAllRecords] = useState<LocalRecord[]>(() => db.getAllRecords());

  const reloadAll = useCallback(() => {
    setWorkers(db.getWorkers());
    setGardenOwners(db.getGardenOwners());
    setAllRecords(db.getAllRecords());
  }, []);

  const createWorker = useCallback((name: string) => {
    const w = db.createWorker(name);
    setWorkers(db.getWorkers());
    return w;
  }, []);

  const updateWorker = useCallback((id: number, name: string) => {
    db.updateWorker(id, name);
    setWorkers(db.getWorkers());
  }, []);

  const deleteWorker = useCallback((id: number) => {
    db.deleteWorker(id);
    setWorkers(db.getWorkers());
  }, []);

  const createGardenOwner = useCallback((name: string) => {
    const g = db.createGardenOwner(name);
    setGardenOwners(db.getGardenOwners());
    return g;
  }, []);

  const updateGardenOwner = useCallback((id: number, name: string) => {
    db.updateGardenOwner(id, name);
    setGardenOwners(db.getGardenOwners());
  }, []);

  const deleteGardenOwner = useCallback((id: number) => {
    db.deleteGardenOwner(id);
    setGardenOwners(db.getGardenOwners());
  }, []);

  const upsertRecord = useCallback((input: { workerId: number; gardenOwnerId: number; date: string; columns: number[][]; colBags?: number[]; colCellBags?: number[][]; jobType?: string | null; calcType?: string | null; pricePerKg?: number; coopWorkerIds?: number[] | null }) => {
    const r = db.upsertRecord(input);
    setAllRecords(db.getAllRecords());
    return r;
  }, []);

  const updateRecord = useCallback((id: number, input: { workerId: number; gardenOwnerId: number; date: string; columns: number[][]; colBags?: number[]; colCellBags?: number[][]; jobType?: string | null; calcType?: string | null; pricePerKg?: number; coopWorkerIds?: number[] | null }) => {
    const r = db.updateRecord(id, input);
    setAllRecords(db.getAllRecords());
    return r;
  }, []);

  const snapshotLegacyRecordPrices = useCallback((workerId: number, price: number, excludeRecordId?: number) => {
    const changed = db.snapshotLegacyRecordPrices(workerId, price, excludeRecordId);
    if (changed) setAllRecords(db.getAllRecords());
    return changed;
  }, []);

  const setDayCoopWorkers = useCallback((params: { workerId: number; gardenOwnerId: number; date: string; jobType?: string | null; calcType?: string | null; partnerIds: number[]; fallbackPricePerKg?: number | null }) => {
    const res = db.setDayCoopWorkers(params);
    if (res.updated) setAllRecords(db.getAllRecords());
    return res;
  }, []);

  const deleteRecord = useCallback((id: number) => {
    db.deleteRecord(id);
    setAllRecords(db.getAllRecords());
  }, []);

  return (
    <LocalDataContext.Provider value={{
      workers, gardenOwners, allRecords,
      createWorker, updateWorker, deleteWorker,
      createGardenOwner, updateGardenOwner, deleteGardenOwner,
      upsertRecord, updateRecord, snapshotLegacyRecordPrices, setDayCoopWorkers, deleteRecord,
      reloadAll,
    }}>
      {children}
    </LocalDataContext.Provider>
  );
}

export function useLocalData() {
  const ctx = useContext(LocalDataContext);
  if (!ctx) throw new Error("useLocalData must be inside LocalDataProvider");
  return ctx;
}
