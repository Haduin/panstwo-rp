import type { GovernmentRepresentativeDto } from '../../../api/generated';

export interface GovernmentRepresentativesProps {
  /** urzędy upoważnione do przedstawiania stanowiska Rządu, w kolejności z pisma przewodniego */
  representatives: GovernmentRepresentativeDto[];
  /** numer druku: odnośnik do pisma przewodniego */
  printNumber: string;
}
