import type { TooltipContentProps } from 'recharts';
import type { NameType, ValueType } from 'recharts/types/component/DefaultTooltipContent';

/** propsy, które recharts przekazuje do `Tooltip content` */
export type MonthTooltipProps = TooltipContentProps<ValueType, NameType>;
